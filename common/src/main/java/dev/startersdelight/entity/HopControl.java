package dev.startersdelight.entity;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.MoveControl;

/** Moves in hops with short breaks in between, while still following paths like a normal mob. */
@SuppressWarnings({"rawtypes", "unchecked"}) // generic since Minecraft 26.4
class HopControl extends MoveControl {
    private static final double CLOSE_ENOUGH = 0.01;
    private static final float TURN_SPEED = 30.0F;

    private final DoughBlob blob;
    private int breakTicks;

    HopControl(DoughBlob blob) {
        super(blob);
        this.blob = blob;
    }

    @Override
    public void tick() {
        if (operation != Operation.MOVE_TO) {
            blob.setZza(0.0F);
            return;
        }
        operation = Operation.WAIT;
        double x = wantedX - blob.getX();
        double z = wantedZ - blob.getZ();
        if (x * x + z * z < CLOSE_ENOUGH) {
            blob.setZza(0.0F);
            return;
        }
        float direction = (float) (Mth.atan2(z, x) * Mth.RAD_TO_DEG) - 90.0F;
        blob.setYRot(rotlerp(blob.getYRot(), direction, TURN_SPEED));

        float speed = (float) (speedModifier * blob.getAttributeValue(Attributes.MOVEMENT_SPEED));
        if (blob.onGround() && !blob.isInWater()) {
            if (breakTicks-- > 0) {
                blob.setSpeed(0.0F);
                return;
            }
            breakTicks = 6 + blob.getRandom().nextInt(6);
            blob.getJumpControl().jump();
            blob.playHopSound();
        }
        blob.setSpeed(speed);
    }
}
