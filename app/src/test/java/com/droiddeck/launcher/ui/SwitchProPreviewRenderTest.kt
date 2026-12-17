package com.droiddeck.launcher.ui

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.inspector.WindowInspector
import android.hardware.input.InputManager
import android.view.InputDevice
import android.view.KeyCharacterMap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.*
import com.droiddeck.launcher.input.*
import com.droiddeck.launcher.session.SessionPrefs
import com.droiddeck.launcher.session.SessionService
import com.droiddeck.launcher.gpu.FrameGen
import com.droiddeck.launcher.gpu.Lossless
import org.robolectric.RuntimeEnvironment
import org.robolectric.shadows.InputDeviceBuilder
import org.robolectric.Shadows.shadowOf
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.ParameterizedRobolectricTestRunner.Parameters
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(ParameterizedRobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
internal class SwitchProPreviewRenderTest(private val page: String) {
    @get:Rule val compose = createRobolectricComposeRule()

    @Test fun handheld() = render("handheld")

    @Test @Config(qualifiers = "w540dp-h960dp-port-xhdpi")
    fun portrait() = render("portrait")

    /** A 21:9 phone held upright, where side panels and two-column rows run out of width first. */
    @Test @Config(qualifiers = "w411dp-h960dp-port-xhdpi")
    fun tall() = render("tall")

    private fun render(size: String) {
        val context = RuntimeEnvironment.getApplication()
        val pad = InputDeviceBuilder.newBuilder().setId(60).setName("Odin Controller").setDescriptor("preview")
            .setExternal(true).setVendorId(0x2020).setProductId(0x0111)
            .setSources(InputDevice.SOURCE_GAMEPAD or InputDevice.SOURCE_JOYSTICK)
            .setKeyboardType(InputDevice.KEYBOARD_TYPE_NON_ALPHABETIC)
            .setKeyCharacterMap(KeyCharacterMap.load(KeyCharacterMap.VIRTUAL_KEYBOARD)).build()
        shadowOf(context.getSystemService(InputManager::class.java)).addInputDevice(pad)
        SessionPrefs.setSteamController(context, SessionPrefs.CONTROLLER_SWITCH_PRO)
        SessionPrefs.setSwitchProInputDevice(context, if (page == "off") "" else PhysicalInputKey.identity(pad))
        compose.setContent {
            DroidDeckTheme {
                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                    when (page) {
                        "buttons" -> {
                            val profile = InputLibraries.read(context).profile(InputProfile.GAME)
                            InputButtonsPane(profile.binding(InputRole.PHYSICAL), profileLabel(context, profile), null, {}, {})
                        }
                        "drawer" -> SessionDrawer(true, SessionDrawerPage.CONTROLLER, false, {}, previewPadActions())
                        else -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp)) {
                            ModeSheetRows(ModeSettings(mode = SessionService.MODE_STEAM, resolution = "auto",
                                hdr = false, hdrReason = null, steamController = SessionPrefs.CONTROLLER_SWITCH_PRO,
                                touchMode = "auto", suspendPolicy = "auto", oscMode = "auto", directAudio = null, mic = null),
                                ModeSettingsActions(onResolution = {}, onHdr = {}, onTouch = {}, onSuspendPolicy = {}, onOsc = {},
                                    onInputSettings = {}, onDirectAudio = {}, onMic = {}, onDismiss = {}), SheetTab.CONTROLS)
                        }
                    }
                }
            }
        }
        compose.mainClock.advanceTimeBy(2000)
        compose.waitForIdle()
        if (page == "drawer" && !compose.runOnIdle { DrawerSectionState.isOpen("controller-pad") }) {
            compose.onNodeWithTag("drawer-section-controller-pad").performScrollTo().performClick()
            compose.mainClock.advanceTimeBy(1000)
        }
        if (page != "buttons") {
            compose.onNodeWithText(context.getString(com.droiddeck.launcher.R.string.switch_pro_input_hint)).performScrollTo()
            if (page != "drawer") compose.onNodeWithTag("setting-back-hold").performScrollTo()
        }
        compose.mainClock.advanceTimeBy(1000)
        compose.waitForIdle()
        compose.runOnIdle { save(size) }
    }

    private fun save(size: String) {
        // A dialog has its own window; the last one is on top.
        val view = WindowInspector.getGlobalWindowViews().last()
        assertTrue("$page: empty bounds", view.width > 0 && view.height > 0)
        val image = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(image))
        val pixels = IntArray(image.width * image.height)
        image.getPixels(pixels, 0, image.width, 0, 0, image.width, image.height)
        assertTrue("$page: drew one flat colour", pixels.any { it != pixels.first() })
        val out = File("build/test-results/testReleaseUnitTest/preview-renders/$size/$page.png")
        out.parentFile?.mkdirs()
        out.outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
        image.recycle()
    }

    companion object {
        @JvmStatic @Parameters(name = "{0}")
        fun cases(): List<Array<Any>> = listOf("off", "enabled", "drawer", "buttons").map { arrayOf<Any>(it) }
    }
}

private fun previewPadActions(
    steam: Boolean = true, desktop: Boolean = false, secondScreen: SecondScreenMode? = null, inputGame: Pair<String, String>? = null,
    snapshotsOn: Boolean = false,
): DrawerActions = DrawerActions(
    padType = SessionPrefs.CONTROLLER_SWITCH_PRO, snapshotsOn = snapshotsOn,
    steam = steam, desktop = desktop, title = if (!steam && !desktop) "Hades" else null,
    isHomeApp = false, androidApps = emptyList(),
    hudOn = true, onHud = {},
    frameGen = FrameGen.Mode.OFF, onFrameGenPick = {},
    lossless = Lossless.State.NONE,
    oscMode = SessionPrefs.OSC_AUTO, onOsc = {},
    suspendPolicy = SessionPrefs.SUSPEND_MANUAL, onSuspendPolicy = {},
    backActionsInverted = false, onBackActionsInverted = {},
    touchMode = SessionPrefs.TOUCH_AUTO, onTouch = {}, touchAuto = "direct",
    fexPreset = "", onFexPreset = {},
    secondScreenMode = secondScreen ?: SecondScreenMode.NONE, onSecondScreenMode = {}, secondScreenNone = secondScreen == null,
    secondScreenDisplays = listOfNotNull(secondScreen?.let { SecondScreenDisplay(2, "Built-in · 1240×1080") }),
    selectedSecondScreenDisplay = if (secondScreen != null) 2 else -1, onSecondScreenDisplay = {},
    gameSwapAvailable = secondScreen != null, sessionPanelsAvailable = secondScreen != null,
    onKeyboard = {}, onHardwareKeyboard = {},
    onSteamMenu = if (steam) ({}) else null, onQam = if (steam) ({}) else null,
    onLaunchAndroidApp = { _, _ -> }, onBackground = {}, onShareLogs = {}, onStop = {}, onClose = {},
    inputGame = inputGame, gesturesForGame = inputGame != null, onEditLayout = {},
)
