package tekkit.netherores;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.monster.zombie.ZombifiedPiglin;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** An ore that angers pigmen when mined and, when removed, may arm another ore to explode. */
public class NetherOreBlock extends Block {
	public static final BooleanProperty ARMED = BooleanProperty.create("armed");

	private static final int FUSE_TICKS = 75;
	private static final int ANGER_RANGE = 32;

	public NetherOreBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(ARMED, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(ARMED);
	}

	/** Only called when a player mines the ore and it drops, so not in creative mode or with the wrong tool. */
	@Override
	public void playerDestroy(ServerLevel level, ServerPlayer player, BlockPos pos, BlockState state, @Nullable BlockEntity blockEntity, ItemStack tool) {
		super.playerDestroy(level, player, pos, state, blockEntity, tool);
		angerPigmen(level, player, pos);
	}

	/** Starts the fuse however the ore came to be armed here: by another ore, a piston or a command. */
	@Override
	protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
		super.onPlace(state, level, pos, oldState, movedByPiston);

		if (state.getValue(ARMED)) {
			// Does nothing if a fuse is already burning here.
			level.scheduleTick(pos, this, FUSE_TICKS);
		}
	}

	/** Called when the ore is gone for any reason, but not when it only becomes armed. */
	@Override
	protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
		super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
		armAnother(level, pos);
	}

	@Override
	protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		if (state.getValue(ARMED)) {
			Vec3 center = Vec3.atCenterOf(pos);
			int power = level.getGameRules().get(NetherOres.EXPLOSION_POWER);
			level.explode(null, center.x, center.y, center.z, power, true, Level.ExplosionInteraction.BLOCK);
		}
	}

	/** Smoke from the open faces. The original never smoked from the bottom. */
	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		if (!state.getValue(ARMED)) {
			return;
		}

		for (Direction side : Direction.values()) {
			if (side != Direction.DOWN && !level.getBlockState(pos.relative(side)).isSolidRender()) {
				level.addParticle(ParticleTypes.SMOKE,
						pos.getX() + alongFace(side.getStepX(), random),
						pos.getY() + alongFace(side.getStepY(), random),
						pos.getZ() + alongFace(side.getStepZ(), random),
						0, 0, 0);
			}
		}
	}

	/** Just outside the block in the direction the face points, anywhere on the face otherwise. */
	private static double alongFace(int step, RandomSource random) {
		return step == 0 ? random.nextFloat() : 0.5 + 0.5625 * step;
	}

	private static void armAnother(ServerLevel level, BlockPos removed) {
		RandomSource random = level.getRandom();
		int tries = level.getGameRules().get(NetherOres.ARMING_TRIES);

		for (int i = 0; i < tries; i++) {
			int x = random.nextInt(3) - 1;
			int y = random.nextInt(3) - 1;
			int z = random.nextInt(3) - 1;

			// Only corners count. The other positions waste the try, as in the original.
			if (x == 0 || y == 0 || z == 0) {
				continue;
			}

			BlockPos pos = removed.offset(x, y, z);

			// Never load a chunk to look for an ore.
			if (!level.isLoaded(pos)) {
				continue;
			}

			BlockState state = level.getBlockState(pos);

			if (state.getBlock() instanceof NetherOreBlock) {
				level.setBlockAndUpdate(pos, state.setValue(ARMED, true));
				level.playSound(null, removed, SoundEvents.TNT_PRIMED, SoundSource.BLOCKS, 1.0F, 1.0F);
				return;
			}
		}
	}

	private static void angerPigmen(ServerLevel level, ServerPlayer player, BlockPos pos) {
		List<ZombifiedPiglin> hit = level.getEntitiesOfClass(ZombifiedPiglin.class, new AABB(pos).inflate(ANGER_RANGE));
		Set<ZombifiedPiglin> angry = new HashSet<>(hit);

		for (ZombifiedPiglin pigman : hit) {
			angry.addAll(level.getEntitiesOfClass(ZombifiedPiglin.class, pigman.getBoundingBox().inflate(ANGER_RANGE)));
		}

		angry.forEach(pigman -> pigman.setTarget(player));
		hit.forEach(pigman -> pigman.hurtServer(level, level.damageSources().playerAttack(player), 0));
	}
}
