package net.gini.android.bank.sdk.exampleapp.ui.resources

import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import net.gini.android.bank.sdk.exampleapp.ui.ConfigurationViewModel
import net.gini.android.bank.sdk.exampleapp.ui.MainActivity

/**
 * Sets the two onboarding flags through MainActivity's own [ConfigurationViewModel], the same
 * hook [ReturnAssistantSkontoConfigurator] and [CreditNoteHintConfigurator] use.
 * `ConfigurationViewModel.configureGiniBank` forwards them to the SDK as
 * `showOnboardingAtFirstRun` / `showOnboarding`, which `GiniCaptureFragment.onViewCreated` reads
 * to decide whether the onboarding opens. The configuration is applied when the capture flow
 * starts, so this must be called before tapping an entry point.
 *
 * [applyOnboardingConfiguration]'s `atFirstRun` is exactly the flag the settings switch
 * `switchOnboardingScreensAtFirstRun` writes (`isOnboardingAtFirstRunEnabled`,
 * `ConfigurationActivity.kt:414`); `atEveryLaunch` is the flag of
 * `switchOnboardingScreensAtEveryLaunch` (`isOnboardingAtEveryLaunchEnabled`,
 * `ConfigurationActivity.kt:420`).
 *
 * ## Why not the Settings switch
 *
 * Tapping a settings switch is the known flaky path in this suite: on some screen sizes
 * `scrollTo()` parks the switch under the navigation bar of the edge-to-edge settings screen, the
 * tap leaves the app, and the next Espresso action fails (see [CreditNoteHintConfigurator]). The
 * configurator sets the very flag the switch writes, so only the tap moves off the UI.
 *
 * Each [ActivityScenario] gets its own [ConfigurationViewModel], so a test that launches a new
 * MainActivity must call this again on the new scenario.
 */
object OnboardingConfigurator {

    fun applyOnboardingConfiguration(
        scenario: ActivityScenario<MainActivity>,
        atFirstRun: Boolean,
        atEveryLaunch: Boolean
    ) {
        scenario.onActivity { activity ->
            val viewModel = ViewModelProvider(activity)[ConfigurationViewModel::class.java]
            viewModel.setConfiguration(
                viewModel.configurationFlow.value.copy(
                    isOnboardingAtFirstRunEnabled = atFirstRun,
                    isOnboardingAtEveryLaunchEnabled = atEveryLaunch
                )
            )
        }
    }
}
