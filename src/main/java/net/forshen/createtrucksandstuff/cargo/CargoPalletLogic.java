package net.forshen.createtrucksandstuff.cargo;

import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.content.logistics.box.PackageItem;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.forshen.createtrucksandstuff.cargo.CargoGroup.Cell;
import net.forshen.createtrucksandstuff.cargo.CargoGroup.Seam;
import net.forshen.createtrucksandstuff.cargo.CargoGroup.Side;
import net.forshen.createtrucksandstuff.cargo.CratePlan.Crate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * What every {@link CargoPalletHolder} does with its pallet: 27 packages in and out by hand, wrench links toward its
 * neighbours, the crates' click shape and dropping the packages when it is mined.
 */
public final class CargoPalletLogic {
    // linked toward that side: a group needs both holders to be linked toward each other
    public static final BooleanProperty LINKED_NORTH = BooleanProperty.create("linked_north");
    public static final BooleanProperty LINKED_EAST = BooleanProperty.create("linked_east");
    public static final BooleanProperty LINKED_SOUTH = BooleanProperty.create("linked_south");
    public static final BooleanProperty LINKED_WEST = BooleanProperty.create("linked_west");
    /**
     * Set only on the client's copy of a truck, while nothing is loaded on the pallet's group: the pallet is not drawn
     * then. See {@link EmptyPallets}; never in the world.
     */
    public static final BooleanProperty PALLET_HIDDEN = BooleanProperty.create("pallet_hidden");
    private static final Map<Side, BooleanProperty> LINKED =
        Map.of(Side.NORTH, LINKED_NORTH, Side.EAST, LINKED_EAST, Side.SOUTH, LINKED_SOUTH, Side.WEST, LINKED_WEST);
    private static final String CANNOT_CONNECT = "create_trucksandstuff.cargo_pallet.cannot_connect";
    private static final int BLOCK_PIXELS = 16;

    private CargoPalletLogic() {
    }

    public static BooleanProperty linked(Side side) {
        return LINKED.get(side);
    }

    /** {@code state} with no links, for a holder's default state. */
    public static BlockState unlinked(BlockState state) {
        BlockState unlinked = state;

        for (Side side : Side.values()) {
            unlinked = unlinked.setValue(linked(side), false);
        }

        return unlinked;
    }

    /** The holders around height {@code y} and the sides they are linked toward, for {@link CargoGroup}. */
    public static CargoGroup.Links links(BlockGetter level, int y) {
        return new CargoGroup.Links() {
            @Override
            public boolean isPallet(Cell cell) {
                return level.getBlockState(new BlockPos(cell.x(), y, cell.z())).getBlock() instanceof CargoPalletHolder;
            }

            @Override
            public boolean linked(Cell cell, Side side) {
                BlockState state = level.getBlockState(new BlockPos(cell.x(), y, cell.z()));

                return state.getBlock() instanceof CargoPalletHolder && state.getValue(CargoPalletLogic.linked(side));
            }
        };
    }

    /**
     * Whether the Cargo Pallet at {@code position} rides in a tower: its whole group is Cargo Pallets standing on holders
     * that hold crates, each of them the bottom of the tower (no holder below) or in the tower itself.
     */
    public static boolean joinsTower(BlockGetter level, BlockPos position) {
        CargoGroup group = CargoGroup.of(new Cell(position.getX(), position.getZ()), links(level, position.getY()));

        for (Cell member : group.cells()) {
            BlockPos memberPosition = new BlockPos(member.x(), position.getY(), member.z());
            BlockPos below = memberPosition.below();
            BlockState belowState = level.getBlockState(below);

            if (!(level.getBlockState(memberPosition).getBlock() instanceof CargoPalletBlock)) {
                return false;
            }

            if (!(belowState.getBlock() instanceof CargoPalletHolder holder) || !holder.holdsCrates(belowState)) {
                return false;
            }

            boolean bottom = !(level.getBlockState(below.below()).getBlock() instanceof CargoPalletHolder);

            if (!bottom && !joinsTower(level, below)) {
                return false;
            }
        }

        return true;
    }

    public static Side rotatedSide(Side side, Rotation rotation) {
        return side(rotation.rotate(direction(side)));
    }

    public static Side mirroredSide(Side side, Mirror mirror) {
        return side(mirror.mirror(direction(side)));
    }

    // a truck turns its blocks with it, and the links with them
    public static BlockState rotateLinks(BlockState turned, BlockState original, Rotation rotation) {
        BlockState result = turned;

        for (Side side : Side.values()) {
            result = result.setValue(linked(rotatedSide(side, rotation)), original.getValue(linked(side)));
        }

        return result;
    }

    public static BlockState mirrorLinks(BlockState mirrored, BlockState original, Mirror mirror) {
        BlockState result = mirrored;

        for (Side side : Side.values()) {
            result = result.setValue(linked(mirroredSide(side, mirror)), original.getValue(linked(side)));
        }

        return result;
    }

    /**
     * A side face links toward that side, the top or bottom face toward the edge nearest the click. Like Create's
     * Mechanical Crafter, one click joins the two whole groups when they stay within 3×3, or splits a group along the
     * line clicked.
     */
    public static InteractionResult wrenchLink(BlockState state, UseOnContext context) {
        Level level = context.getLevel();
        BlockPos position = context.getClickedPos();
        Side side = clickedSide(context.getClickedFace(), context.getClickLocation(), position);
        BlockState neighbour = level.getBlockState(position.relative(direction(side)));
        Cell cell = new Cell(position.getX(), position.getZ());
        CargoGroup.Links links = links(level, position.getY());

        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }

        if (neighbour.getBlock() instanceof CargoPalletHolder && state.getValue(linked(side))
            && neighbour.getValue(linked(side.opposite()))) {
            setLinked(level, position.getY(), CargoGroup.seamsToUnlink(cell, side, links), false);
            IWrenchable.playRotateSound(level, position);

            return InteractionResult.SUCCESS;
        }

        if (!CargoGroup.canLink(cell, side, links)) {
            Player player = context.getPlayer();

            if (player != null) {
                player.displayClientMessage(Component.translatable(CANNOT_CONNECT), true);
            }

            return InteractionResult.FAIL;
        }

        setLinked(level, position.getY(), CargoGroup.seamsToLink(cell, side, links), true);
        IWrenchable.playRotateSound(level, position);

        return InteractionResult.SUCCESS;
    }

    /** Sets the link flags of the holders at height {@code y} on both sides of each seam. */
    static void setLinked(Level level, int y, Set<Seam> seams, boolean linked) {
        for (Seam seam : seams) {
            setLinked(level, y, seam.cell(), seam.side(), linked);
            setLinked(level, y, seam.cell().step(seam.side()), seam.side().opposite(), linked);
        }
    }

    private static void setLinked(Level level, int y, Cell cell, Side side, boolean linked) {
        BlockPos position = new BlockPos(cell.x(), y, cell.z());

        level.setBlock(position, level.getBlockState(position).setValue(linked(side), linked), Block.UPDATE_ALL);
    }

    /** The side a wrench click on {@code face} at {@code location} links toward; the edge indicator shows the same. */
    public static Side clickedSide(Direction face, Vec3 location, BlockPos position) {
        if (face.getAxis().isHorizontal()) {
            return side(face);
        }

        double offsetX = location.x - position.getX() - 0.5;
        double offsetZ = location.z - position.getZ() - 0.5;

        if (Math.abs(offsetX) > Math.abs(offsetZ)) {
            return offsetX > 0 ? Side.EAST : Side.WEST;
        }

        return offsetZ > 0 ? Side.SOUTH : Side.NORTH;
    }

    public static Direction direction(Side side) {
        return switch (side) {
            case NORTH -> Direction.NORTH;
            case EAST -> Direction.EAST;
            case SOUTH -> Direction.SOUTH;
            case WEST -> Direction.WEST;
        };
    }

    private static Side side(Direction direction) {
        return switch (direction) {
            case EAST -> Side.EAST;
            case SOUTH -> Side.SOUTH;
            case WEST -> Side.WEST;
            default -> Side.NORTH;
        };
    }

    /** {@code base} and, when the group draws crates over this holder, a box up to their top, so they click like it. */
    public static VoxelShape shape(VoxelShape base, BlockGetter level, BlockPos position, int palletTop) {
        int crateTop = crateTop(level, position);

        if (crateTop == 0) {
            return base;
        }

        return Shapes.or(base, Block.box(0, palletTop, 0, 16, palletTop + crateTop, 16));
    }

    /**
     * The group's crate plan without the crates over a holder that holds none, such as a Corner, and lowered to stay in
     * its block, so a pallet in the block above stands on the load.
     */
    public static List<Crate> plan(BlockGetter level, CargoGroup group, int y) {
        List<Crate> plan = CratePlan.squeezed(CratePlan.plan(group.width(), group.depth()),
            BLOCK_PIXELS - highestPalletTop(level, group, y));

        return CratePlan.without(plan, blocked(level, group, y));
    }

    /** Whether the group draws no crates over some of its holders, so straps over the whole group would hang over them. */
    public static boolean cutsCrates(BlockGetter level, CargoGroup group, int y) {
        return !blocked(level, group, y).isEmpty();
    }

    // the cells, from the group's origin, of the holders that hold no crates
    private static Set<Cell> blocked(BlockGetter level, CargoGroup group, int y) {
        Set<Cell> blocked = new HashSet<>();

        for (Cell member : group.cells()) {
            BlockState state = level.getBlockState(new BlockPos(member.x(), y, member.z()));

            if (state.getBlock() instanceof CargoPalletHolder holder && !holder.holdsCrates(state)) {
                blocked.add(new Cell(member.x() - group.minX(), member.z() - group.minZ()));
            }
        }

        return blocked;
    }

    private static int highestPalletTop(BlockGetter level, CargoGroup group, int y) {
        int highest = 0;

        for (Cell member : group.cells()) {
            BlockState state = level.getBlockState(new BlockPos(member.x(), y, member.z()));

            if (state.getBlock() instanceof CargoPalletHolder holder) {
                highest = Math.max(highest, holder.palletTop(state));
            }
        }

        return highest;
    }

    // the top of the crates the group draws over this holder, in pixels above its pallet; 0 without crates
    private static int crateTop(BlockGetter level, BlockPos position) {
        CargoGroup group = CargoGroup.of(new Cell(position.getX(), position.getZ()), links(level, position.getY()));
        int count = PalletTower.count(level, group, position.getY());
        int localX = position.getX() - group.minX();
        int localZ = position.getZ() - group.minZ();
        int top = 0;

        for (Crate crate : CratePlan.visible(plan(level, group, position.getY()), count, group.pallets())) {
            int along = crate.alongX() ? localX - crate.x() : localZ - crate.z();
            boolean onRow = crate.alongX() ? localZ == crate.z() : localX == crate.x();

            if (!onRow || along < 0 || along >= crate.length()) {
                continue;
            }

            top = Math.max(top, crate.bottom() + crate.height());
        }

        return top;
    }

    /** A package in hand goes into the first free slot. */
    public static ItemInteractionResult addPackage(ItemStack stack, Level level, BlockPos position) {
        if (!PackageItem.isPackage(stack) || !(level.getBlockEntity(position) instanceof CargoPalletBlockEntity pallet)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }

        if (level.isClientSide) {
            return ItemInteractionResult.SUCCESS;
        }

        for (int slot = 0; slot < pallet.slots.getSlots(); slot++) {
            if (!pallet.slots.getStackInSlot(slot).isEmpty()) {
                continue;
            }

            pallet.slots.setStackInSlot(slot, stack.split(1));

            return ItemInteractionResult.SUCCESS;
        }

        return ItemInteractionResult.CONSUME;
    }

    /** An empty hand takes the last package off. */
    public static InteractionResult takePackage(Level level, BlockPos position, Player player) {
        if (!player.getMainHandItem().isEmpty() || !(level.getBlockEntity(position) instanceof CargoPalletBlockEntity pallet)) {
            return InteractionResult.PASS;
        }

        // the client knows only the count, not the packages
        if (level.isClientSide) {
            return pallet.clientCount() > 0 ? InteractionResult.SUCCESS : InteractionResult.PASS;
        }

        for (int slot = pallet.slots.getSlots() - 1; slot >= 0; slot--) {
            ItemStack stack = pallet.slots.getStackInSlot(slot);

            if (stack.isEmpty()) {
                continue;
            }

            pallet.slots.setStackInSlot(slot, ItemStack.EMPTY);
            player.getInventory().placeItemBackInInventory(stack);

            return InteractionResult.CONSUME;
        }

        return InteractionResult.PASS;
    }

    /** Drops the packages, when a holder is mined or turned back into a plain deck. */
    public static void dropPackages(Level level, BlockPos position) {
        if (!(level.getBlockEntity(position) instanceof CargoPalletBlockEntity pallet)) {
            return;
        }

        NonNullList<ItemStack> packages = NonNullList.create();

        for (int slot = 0; slot < pallet.slots.getSlots(); slot++) {
            packages.add(pallet.slots.getStackInSlot(slot));
        }

        Containers.dropContents(level, position, packages);
    }
}
