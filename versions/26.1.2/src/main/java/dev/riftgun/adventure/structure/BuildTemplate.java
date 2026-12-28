package dev.riftgun.adventure.structure;

import dev.riftgun.RiftGun;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.*;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.*;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.LevelResource;

/** Sparse single-palette vanilla structure NBT. Positions in memory are relative to the build anchor. */
public record BuildTemplate(BlockPos size, BlockPos anchor, List<Cell> cells, List<BlockPos> guards) {
    public BuildTemplate(BlockPos size, BlockPos anchor, List<Cell> cells) {
        this(size,anchor,cells,List.of());
    }
    public record Cell(BlockPos offset, BlockState state, CompoundTag data) {}
    static final String PLATFORM = "acid_platform";
    static final BlockPos DECK = new BlockPos(19,11,19);
    static final int MAX_AXIS = 128;
    static final int MAX_CELLS = 262144;
    private static final String ANCHOR = "riftgun_anchor";
    private static final Map<ResourceManager,BuildTemplate> CACHE = new WeakHashMap<>();

    static int volume(BlockPos size) {
        if (size.getX()<1 || size.getY()<1 || size.getZ()<1 ||
            size.getX()>MAX_AXIS || size.getY()>MAX_AXIS || size.getZ()>MAX_AXIS)
            throw new BuildError("command.riftgun.editor.size");
        return size.getX()*size.getY()*size.getZ();
    }

    static String name(String name) {
        if (name.startsWith("riftgun:")) name = name.substring(8);
        if (!Identifier.isValidPath(name) || name.isEmpty() || name.length()>160)
            throw new BuildError("command.riftgun.editor.filename");
        for (String part : name.split("/",-1))
            if (part.isEmpty() || part.startsWith(".") || part.endsWith("."))
                throw new BuildError("command.riftgun.editor.path");
        return name;
    }

    static Path folder(MinecraftServer server) {
        return server.getWorldPath(LevelResource.GENERATED_DIR).resolve(RiftGun.MOD_ID).resolve("structures").normalize();
    }

    static Path file(MinecraftServer server, String name) {
        Path folder = folder(server);
        Path path = folder.resolve(name(name)+".nbt").normalize();
        if (!path.startsWith(folder)) throw new BuildError("command.riftgun.editor.path");
        for (Path p = path; p!=null && p.startsWith(server.getWorldPath(LevelResource.GENERATED_DIR).normalize()); p=p.getParent())
            if (Files.isSymbolicLink(p)) throw new BuildError("command.riftgun.editor.link");
        return path;
    }

    // StructureTemplateManager also searches generated/<namespace>/structures.
    // Natural generation and explicit builtin loads must never read a player's working copy.
    private static final Map<ResourceManager, Map<String, BuildTemplate>> ROOMS = new WeakHashMap<>();

    static BuildTemplate room(ResourceManager resources, String name) throws IOException {
        Map<String, BuildTemplate> rooms;
        synchronized (ROOMS) {
            rooms = ROOMS.computeIfAbsent(resources, ignored -> new java.util.concurrent.ConcurrentHashMap<>());
        }
        var existing = rooms.get(name);
        if (existing != null) return existing;
        // Decode outside the cache lock. Concurrent generators may race on first use.
        var decoded = builtin(resources, name);
        LabyrinthPlan.validate(name, decoded);
        var winner = rooms.putIfAbsent(name, decoded);
        return winner == null ? decoded : winner;
    }

    static synchronized BuildTemplate platform(ResourceManager resources) {
        return CACHE.computeIfAbsent(resources, manager -> {
            try { return builtin(manager,PLATFORM); }
            catch (IOException e) { throw new IllegalStateException("Cannot read acid platform", e); }
        });
    }

    static BuildTemplate builtin(ResourceManager resources, String name) throws IOException {
        var id = Identifier.fromNamespaceAndPath(RiftGun.MOD_ID,"structure/"+name(name)+".nbt");
        try (InputStream stream = resources.open(id)) {
            return decode(NbtIo.readCompressed(stream, NbtAccounter.create(128L << 20)),name);
        }
    }

    static BuildTemplate read(Path path, String name) throws IOException {
        return decode(NbtIo.readCompressed(path, NbtAccounter.create(128L << 20)),name);
    }

    private static BlockPos position(ListTag list) {
        if (list.size()!=3) throw new BuildError("command.riftgun.editor.coordinates");
        return new BlockPos(list.getInt(0).orElseThrow(),list.getInt(1).orElseThrow(),list.getInt(2).orElseThrow());
    }

    static boolean inside(BlockPos p, BlockPos size) {
        return p.getX()>=0 && p.getY()>=0 && p.getZ()>=0 &&
            p.getX()<size.getX() && p.getY()<size.getY() && p.getZ()<size.getZ();
    }

    private static BuildTemplate decode(CompoundTag root, String name) {
        BlockPos size = position(root.getListOrEmpty("size"));
        volume(size);
        BlockPos anchor = root.contains(ANCHOR) ? position(root.getListOrEmpty(ANCHOR)) :
            PLATFORM.equals(name) ? DECK : new BlockPos(size.getX()/2,0,size.getZ()/2);
        if (!inside(anchor,size)) throw new BuildError("command.riftgun.editor.template_anchor");
        var palette = new ArrayList<BlockState>();
        for (Tag entry : root.getListOrEmpty("palette")) {
            CompoundTag s = (CompoundTag)entry;
            // Shared templates were exported before copper chains split the old block ID.
            if ("minecraft:chain".equals(s.getStringOr("Name", ""))) s.putString("Name", "minecraft:iron_chain");
            // Preserve palette indices when opening drafts saved before the sign was retired.
            if (s.getStringOr("Name", "").equals("riftgun:no_entry_sign")) {
                palette.add(Blocks.AIR.defaultBlockState());
                continue;
            }
            if (!BuiltInRegistries.BLOCK.containsKey(Identifier.parse(s.getStringOr("Name", ""))))
                throw new BuildError("command.riftgun.editor.unknown_block", s.getStringOr("Name", ""));
            palette.add(NbtUtils.readBlockState(BuiltInRegistries.BLOCK,s));
        }
        if (palette.isEmpty()) throw new BuildError("command.riftgun.editor.palette");
        var cells = new ArrayList<Cell>();
        for (Tag entry : root.getListOrEmpty("blocks")) {
            CompoundTag b = (CompoundTag)entry;
            int index = b.getIntOr("state", -1);
            if (index<0 || index>=palette.size()) throw new BuildError("command.riftgun.editor.index");
            BlockState state = palette.get(index);
            if (state.isAir() || state.is(Blocks.STRUCTURE_VOID)) continue;
            BlockPos pos = position(b.getListOrEmpty("pos"));
            if (!inside(pos,size)) throw new BuildError("command.riftgun.editor.outside");
            cells.add(new Cell(pos.subtract(anchor),state,b.contains("nbt") ? b.getCompoundOrEmpty("nbt") : null));
            checkCount(cells.size());
        }
        if (cells.isEmpty()) throw new BuildError("command.riftgun.editor.no_blocks");
        // The editor stores a single binding on the left. Mirror it in memory only for paired storage.
        Set<BlockPos> storageRights=new HashSet<>();
        for (var cell : cells) {
            if (cell.data!=null && PlatformPlan.STORAGE.equals(cell.data.getStringOr("LootTable", "")) &&
                    cell.state.hasProperty(ChestBlock.TYPE) && cell.state.getValue(ChestBlock.TYPE)==ChestType.LEFT)
                storageRights.add(cell.offset.relative(ChestBlock.getConnectedDirection(cell.state)));
        }
        for (int i=0; i<cells.size() && !storageRights.isEmpty(); i++) {
            Cell cell=cells.get(i);
            if (!storageRights.contains(cell.offset) || !cell.state.hasProperty(ChestBlock.TYPE)
                    || cell.state.getValue(ChestBlock.TYPE)!=ChestType.RIGHT) continue;
            CompoundTag data=cell.data==null ? new CompoundTag() : cell.data;
            data.putString("LootTable",PlatformPlan.STORAGE);
            // Right halves with no block entity data in a sparse capture need a tag too.
            if (cell.data==null) cells.set(i,new Cell(cell.offset,cell.state,data));
        }
        LabyrinthPlan.protectCoreBacking(name,cells);
        // A large preview can span many ticks. Build the walls before placing fluids and hanging frames.
        cells.sort(Comparator.comparingInt(c -> c.state.is(Blocks.STRUCTURE_BLOCK) ? 2 :
            c.state.getBlock() instanceof net.minecraft.world.level.block.LiquidBlock ? 1 : 0));
        return new BuildTemplate(size,anchor,List.copyOf(cells));
    }

    static void checkCount(int count) {
        if (count>MAX_CELLS) throw new BuildError("command.riftgun.editor.too_large");
    }

    private static ListTag coords(BlockPos pos) {
        ListTag out = new ListTag();
        out.add(IntTag.valueOf(pos.getX()));
        out.add(IntTag.valueOf(pos.getY()));
        out.add(IntTag.valueOf(pos.getZ()));
        return out;
    }

    private CompoundTag encode() {
        if (cells.isEmpty()) throw new BuildError("command.riftgun.editor.empty");
        CompoundTag root = new CompoundTag();
        root.putInt("DataVersion",SharedConstants.getCurrentVersion().dataVersion().version());
        root.put("size",coords(size));
        root.put(ANCHOR,coords(anchor));
        var palette = new ListTag();
        var ids = new IdentityHashMap<BlockState,Integer>();
        var blocks = new ListTag();
        for (var cell : cells) {
            CompoundTag out = new CompoundTag();
            out.putInt("state",ids.computeIfAbsent(cell.state,s -> {
                palette.add(NbtUtils.writeBlockState(s));
                return palette.size()-1;
            }));
            out.put("pos",coords(cell.offset.offset(anchor)));
            if (cell.data!=null) out.put("nbt",cell.data);
            blocks.add(out);
        }
        root.put("palette",palette);
        root.put("blocks",blocks);
        root.put("entities",new ListTag());
        return root;
    }

    void save(Path file,String name) throws IOException {
        Files.createDirectories(file.getParent());
        Path temporary = Files.createTempFile(file.getParent(),".riftgun-", ".tmp");
        try {
            NbtIo.writeCompressed(encode(),temporary);
            // Verify the compressed file against the same NBT budget and decoder used on import.
            read(temporary,name);
            if (Files.exists(file)) {
                Path backup = file.resolveSibling(file.getFileName()+"."+UUID.randomUUID()+".bak");
                Files.copy(file,backup);
            }
            Files.move(temporary,file,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }
}
