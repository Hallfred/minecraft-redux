package com.haugen.redux.constants;

import software.bernie.geckolib.animation.RawAnimation;

public class EndermanConstantAnimations {
    public static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.enderman.idle");
    public static final RawAnimation WALK = RawAnimation.begin().thenLoop("animation.enderman.walk");
    public static final RawAnimation RUN = RawAnimation.begin().thenLoop("animation.enderman.run");
    public static final RawAnimation ANGRY = RawAnimation.begin().thenLoop("animation.enderman.angry");
    public static final RawAnimation ATTACK = RawAnimation.begin().thenLoop("animation.enderman.attack");
    public static final RawAnimation HOLDING = RawAnimation.begin().thenLoop("animation.enderman.hold");
    public static final RawAnimation IDLE_HOLDING = RawAnimation.begin().thenLoop("animation.enderman.idle_holding");
    public static final RawAnimation WALK_HOLDING = RawAnimation.begin().thenLoop("animation.enderman.walk_holding");
    public static final RawAnimation RUN_HOLDING = RawAnimation.begin().thenLoop("animation.enderman.run_holding");
    public static final RawAnimation POSSESS = RawAnimation.begin().thenLoop("animation.enderman.possess");
    public static final RawAnimation SPIN = RawAnimation.begin().thenLoop("animation.enderman.spin");
    public static final RawAnimation BITE = RawAnimation.begin().thenLoop("animation.enderman.bite");
}
