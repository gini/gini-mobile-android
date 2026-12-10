package net.gini.android.bank.sdk.exampleapp.ui.screens

import android.view.View
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.UiController
import androidx.test.espresso.ViewAction
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.scrollTo
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.isDescendantOfA
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withContentDescription
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiScrollable
import androidx.test.uiautomator.UiSelector
import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import net.gini.android.bank.sdk.exampleapp.ui.resources.AppResources
import org.hamcrest.CoreMatchers.allOf
import org.hamcrest.Matcher

/**
 * The capture SDK's help menu and its three sub-screens.
 *
 * Every text is passed in as a plain String, already resolved for the language under test (see
 * HelpTexts). A `withText(R.string.…)` matcher would resolve the text in the view's own resources
 * and so pass in any language.
 */
class HelpScreen {
    private val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())

    /**
     * Opens the help menu from the camera screen.
     *
     * The help button is clicked with performClick(), not with a touch. The camera screen loads
     * its QR code reader right after it opens and can block the main thread for more than a
     * second. Espresso's touch then lasts that long and becomes a long press, which shows the
     * button's tooltip and does not open the help menu.
     */
    fun openFromCamera(): HelpScreen {
        onView(withId(net.gini.android.capture.R.id.gc_action_show_onboarding))
            .perform(object : ViewAction {
                override fun getConstraints(): Matcher<View> = isDisplayed()
                override fun getDescription() = "click help button via performClick"
                override fun perform(uiController: UiController, view: View) {
                    view.performClick()
                    uiController.loopMainThreadUntilIdle()
                }
            })
        return this
    }

    /**
     * Waits until the top bar shows [expected] as its title. A screen change is a Navigation
     * transaction, which Espresso does not wait for, so the wait is done with UiAutomator.
     */
    fun waitForTitle(expected: String): HelpScreen {
        val title = device.findObject(
            UiSelector().resourceId(AppResources.resId("gc_navigation_bar"))
                .childSelector(UiSelector().text(expected))
        )
        if (!title.waitForExists(HELP_SCREEN_TIMEOUT_MS)) {
            throw AssertionError("Help screen title '$expected' not shown within $HELP_SCREEN_TIMEOUT_MS ms")
        }
        return this
    }

    /** Checks that the help menu shows exactly the rows [expectedTitles], in this order. */
    fun assertHelpItems(expectedTitles: List<String>): HelpScreen {
        val list = device.findObject(By.res(AppResources.resId("gc_help_items")))
        assertWithMessage("Help menu list gc_help_items").that(list).isNotNull()
        val titles = list.findObjects(By.res(AppResources.resId("gc_help_item_title"))).map { it.text }
        assertThat(titles).containsExactlyElementsIn(expectedTitles).inOrder()
        return this
    }

    fun clickHelpItem(title: String): HelpScreen {
        onView(
            allOf(
                withId(net.gini.android.capture.R.id.gc_help_item_title),
                withText(title),
                isDescendantOfA(withId(net.gini.android.capture.R.id.gc_help_items))
            )
        )
            .perform(click())
        return this
    }

    /** Scrolls the list [listId] (a view id name, e.g. "gc_tips_recycleview") until it shows [text]. */
    fun assertListContains(listId: String, text: String): HelpScreen {
        val list = UiScrollable(UiSelector().resourceId(AppResources.resId(listId))).setAsVerticalList()
        assertWithMessage("'$text' shown in $listId")
            .that(list.scrollIntoView(UiSelector().text(text)))
            .isTrue()
        return this
    }

    /** For the file import screen, whose content is a ScrollView and not a list. */
    fun assertScreenContains(text: String): HelpScreen {
        onView(withText(text)).perform(scrollTo()).check(matches(isDisplayed()))
        return this
    }

    fun clickBackButton(): HelpScreen {
        onView(withContentDescription(net.gini.android.capture.R.string.gc_back_button_description)).perform(
            click()
        )
        return this
    }

    /**
     * Checks that the camera screen's help button is displayed and carries [contentDescription]
     * (the menu item's content description, already resolved for the language under test).
     */
    fun assertHelpButtonDisplayed(contentDescription: String): HelpScreen {
        onView(
            allOf(
                withId(net.gini.android.capture.R.id.gc_action_show_onboarding),
                withContentDescription(contentDescription)
            )
        ).check(matches(isDisplayed()))
        return this
    }

    /**
     * Checks that the list [listId] (a view id name, e.g. "gc_formats_list") shows exactly the
     * texts [expectedTexts], in this order, from top to bottom, and nothing else.
     *
     * The list is a RecyclerView, so only the rows on screen exist. It is scrolled from the top to
     * the end page by page, and the texts of each page are collected in screen order. The scroll
     * ends when a page adds no new text, not on `UiScrollable`'s own end signal, which already
     * reports the end while the last row is only partly on screen. The swipes are slow, so the
     * list does not fling past rows between two pages. A view that
     * is GONE (e.g. the photo tips header on the help screen) is not in the tree and so not
     * collected. The texts of these lists are unique, which is what lets the pages be joined
     * without duplicates.
     */
    fun assertListShowsExactly(listId: String, expectedTexts: List<String>): HelpScreen {
        val scrollable = UiScrollable(UiSelector().resourceId(AppResources.resId(listId))).setAsVerticalList()
        var swipes = 0
        var page = visibleListTexts(listId)
        do {
            val before = page
            scrollable.scrollBackward(SLOW_SWIPE_STEPS)
            page = visibleListTexts(listId)
            swipes++
        } while (page != before && swipes < MAX_LIST_SWIPES)
        val shown = LinkedHashSet<String>()
        swipes = 0
        do {
            val countBefore = shown.size
            shown += visibleListTexts(listId)
            scrollable.scrollForward(SLOW_SWIPE_STEPS)
            swipes++
        } while (shown.size > countBefore && swipes < MAX_LIST_SWIPES)
        shown += visibleListTexts(listId)
        assertWithMessage("Texts shown in $listId, top to bottom")
            .that(shown.toList())
            .containsExactlyElementsIn(expectedTexts)
            .inOrder()
        return this
    }

    /** The non-empty TextView texts of the list [listId] that are on screen now, top to bottom. */
    private fun visibleListTexts(listId: String): List<String> {
        val list = device.findObject(By.res(AppResources.resId(listId)))
            ?: throw AssertionError("List $listId not shown")
        return list.findObjects(By.clazz("android.widget.TextView"))
            .sortedWith(compareBy({ it.visibleBounds.top }, { it.visibleBounds.left }))
            .mapNotNull { it.text?.takeIf { text -> text.isNotEmpty() } }
    }

    private companion object {
        const val HELP_SCREEN_TIMEOUT_MS = 5_000L
        const val MAX_LIST_SWIPES = 20

        /** About half a second per swipe (5 ms a step): slow enough that the list does not fling. */
        const val SLOW_SWIPE_STEPS = 100
    }
}
