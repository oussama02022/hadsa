package app.hadsa.ui.scene

/**
 * سجل المشاهد: معرّف `scene.id` في JSON ← محتوى Compose.
 * يجب أن يطابق مفاتيحُه `assets/scenes.json` (اختبار يفحص ذلك، والفاحص يرفض معرّفاً غير مدرج).
 */
object SceneRegistry {
    private val tapTarget: SceneContent = { ctx, params -> TapTargetScene(ctx, params) }

    private val lampSwitch: SceneContent = { ctx, params -> LampSwitchScene(ctx, params) }

    private val tiltBall: SceneContent = { ctx, params -> TiltBallScene(ctx, params) }

    private val dialogEscape: SceneContent = { ctx, params -> DialogEscapeScene(ctx, params) }

    private val thirdShadow: SceneContent = { ctx, params -> ThirdShadowScene(ctx, params) }

    private val eyesFollow: SceneContent = { ctx, params -> EyesFollowScene(ctx, params) }

    private val breathingPillow: SceneContent = { ctx, params -> BreathingPillowScene(ctx, params) }

    private val darkMemory: SceneContent = { ctx, params -> DarkMemoryScene(ctx, params) }

    private val catFridge: SceneContent = { ctx, params -> CatFridgeScene(ctx, params) }
    private val alarmPillow: SceneContent = { ctx, params -> AlarmPillowScene(ctx, params) }

    private val mouseDoor: SceneContent = { ctx, params -> MouseDoorScene(ctx, params) }

    private val glassFloat: SceneContent = { ctx, params -> GlassFloatScene(ctx, params) }

    private val catOrder: SceneContent = { ctx, params -> CatOrderScene(ctx, params) }

    private val catCount: SceneContent = { ctx, params -> CatCountScene(ctx, params) }

    private val brainLies: SceneContent = { ctx, params -> BrainLiesScene(ctx, params) }

    private val breaker: SceneContent = { ctx, params -> BreakerScene(ctx, params) }

    private val silentBell: SceneContent = { ctx, params -> SilentBellScene(ctx, params) }

    private val heavyPillow: SceneContent = { ctx, params -> HeavyPillowScene(ctx, params) }

    val scenes: Map<String, SceneContent> = mapOf(
        "tap_target" to tapTarget,
        "lamp_switch" to lampSwitch,
        "tilt_ball" to tiltBall,
        "dialog_escape" to dialogEscape,
        "cat_fridge" to catFridge,
        "dark_memory" to darkMemory,
        "breathing_pillow" to breathingPillow,
        "eyes_follow" to eyesFollow,
        "third_shadow" to thirdShadow,
        "alarm_pillow" to alarmPillow,
        "mouse_door" to mouseDoor,
        "glass_float" to glassFloat,
        "cat_order" to catOrder,
        "cat_count" to catCount,
        "brain_lies" to brainLies,
        "breaker" to breaker,
        "silent_bell" to silentBell,
        "heavy_pillow" to heavyPillow,
    )
}
