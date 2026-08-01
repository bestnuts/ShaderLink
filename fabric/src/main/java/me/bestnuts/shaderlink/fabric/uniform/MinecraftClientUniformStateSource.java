package me.bestnuts.shaderlink.fabric.uniform;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.food.FoodData;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

import java.util.Objects;
import java.util.function.ToLongFunction;

final class MinecraftClientUniformStateSource {

    private static final int DAY_TICKS = 24_000;
    private final ToLongFunction<ClientLevel> clockTime;

    MinecraftClientUniformStateSource(ToLongFunction<ClientLevel> clockTime) {
        this.clockTime = Objects.requireNonNull(clockTime, "clockTime");
    }

    WorldUniformState world() {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null) {
            return WorldUniformState.EMPTY;
        }

        DeltaTracker deltaTracker = minecraft.getDeltaTracker();
        float partialTick = deltaTracker.getGameTimeDeltaPartialTick(false);
        long clockTime = this.clockTime.applyAsLong(level);
        int dayTimeTicks = (int) Math.floorMod(clockTime, DAY_TICKS);
        long day = Math.floorDiv(clockTime, DAY_TICKS);

        return new WorldUniformState(
                true,
                dayTimeTicks,
                saturatingInt(day),
                dayTimeTicks / (float) DAY_TICKS,
                deltaTracker.getGameTimeDeltaTicks(),
                level.getRainLevel(partialTick),
                level.getThunderLevel(partialTick),
                level.getSkyDarken()
        );
    }

    PlayerUniformState player() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return PlayerUniformState.EMPTY;
        }

        Vec3 position = player.position();
        BlockPos blockPosition = player.blockPosition();
        FoodData food = player.getFoodData();
        return new PlayerUniformState(
                true,
                blockPosition.getX(),
                blockPosition.getY(),
                blockPosition.getZ(),
                (float) (position.x - blockPosition.getX()),
                (float) (position.y - blockPosition.getY()),
                (float) (position.z - blockPosition.getZ()),
                player.getYRot(),
                player.getXRot(),
                player.getHealth(),
                player.getMaxHealth(),
                player.getAbsorptionAmount(),
                food.getFoodLevel(),
                food.getSaturationLevel(),
                player.getArmorValue(),
                player.experienceProgress,
                player.experienceLevel,
                player.getAirSupply(),
                player.getMaxAirSupply()
        );
    }

    CameraPerspective camera() {
        return CameraPerspective.from(Minecraft.getInstance().options.getCameraType());
    }

    private int saturatingInt(long value) {
        if (value < Integer.MIN_VALUE) {
            return Integer.MIN_VALUE;
        }
        if (value > Integer.MAX_VALUE) {
            return Integer.MAX_VALUE;
        }
        return (int) value;
    }

}
