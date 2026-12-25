package app.hadsa.ui.scene

/**
 * سجل المشاهد: معرّف `scene.id` في JSON ← محتوى Compose.
 * يجب أن يطابق مفاتيحُه `assets/scenes.json` (اختبار يفحص ذلك، والفاحص يرفض معرّفاً غير مدرج).
 */
object SceneRegistry {
    private val tapTarget: SceneContent = { ctx, params -> TapTargetScene(ctx, params) }

    private val stopRain: SceneContent = { ctx, params -> StopRainScene(ctx, params) }

    private val sunsetRoom: SceneContent = { ctx, params -> SunsetRoomScene(ctx, params) }

    private val flipDigits: SceneContent = { ctx, params -> FlipDigitsScene(ctx, params) }

    private val choiceCards: SceneContent = { ctx, params -> ChoiceCardsScene(ctx, params) }

    private val peepholeDoor: SceneContent = { ctx, params -> PeepholeDoorScene(ctx, params) }

    private val paintedWindow: SceneContent = { ctx, params -> PaintedWindowScene(ctx, params) }

    private val lyingLens: SceneContent = { ctx, params -> LyingLensScene(ctx, params) }

    private val brakeButton: SceneContent = { ctx, params -> BrakeButtonScene(ctx, params) }

    private val lightBox: SceneContent = { ctx, params -> LightBoxScene(ctx, params) }

    private val oneHand: SceneContent = { ctx, params -> OneHandScene(ctx, params) }

    private val wordGrid: SceneContent = { ctx, params -> WordGridScene(ctx, params) }

    private val catMouse: SceneContent = { ctx, params -> CatMouseScene(ctx, params) }

    private val coinBalance: SceneContent = { ctx, params -> CoinBalanceScene(ctx, params) }

    private val mirrorClock: SceneContent = { ctx, params -> MirrorClockScene(ctx, params) }

    val scenes: Map<String, SceneContent> = mapOf(
        "tap_target" to tapTarget,
        "stop_rain" to stopRain,
        "sunset_room" to sunsetRoom,
        "flip_digits" to flipDigits,
        "choice_cards" to choiceCards,
        "peephole_door" to peepholeDoor,
        "painted_window" to paintedWindow,
        "lying_lens" to lyingLens,
        "brake_button" to brakeButton,
        "light_box" to lightBox,
        "one_hand" to oneHand,
        "word_grid" to wordGrid,
        "cat_mouse" to catMouse,
        "coin_balance" to coinBalance,
        "mirror_clock" to mirrorClock,
    )
}
