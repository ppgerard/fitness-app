package io.github.ppgerard.mevsme.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import io.github.ppgerard.mevsme.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Weeks, months: what follows in time, one at a time, the last one at first. A slide to the right shows the one before, and so does an arrow. */
class Slides(val pager: PagerState, private val scope: CoroutineScope) {
    /** How far the one shown is from the last one. */
    val ago get() = ago(pager.currentPage)
    fun ago(page: Int) = pager.pageCount - 1 - page
    /** Null at the ends. */
    val before get() = step(-1)
    val after get() = step(1)
    private fun step(by: Int): (() -> Unit)? = (pager.targetPage + by).takeIf { it in 0 until pager.pageCount }?.let { page -> { scope.launch { pager.animateScrollToPage(page) } } }
}

/** It goes back to the last one when [what] changes: another period, another last month. */
@Composable
fun rememberSlides(count: Int, what: Any): Slides = key(what, count) {
    val pager = rememberPagerState(count - 1) { count }
    val scope = rememberCoroutineScope()
    remember(pager) { Slides(pager, scope) }
}

/** The one shown, which follows the finger. [page] draws the one that is so many steps ago. */
@Composable
fun Slides(slides: Slides, page: @Composable (Int) -> Unit) =
    HorizontalPager(slides.pager, Modifier.fillMaxWidth().animateContentSize(), pageSpacing = 16.dp, verticalAlignment = Alignment.Top) { page(slides.ago(it)) }

@Composable
fun Arrow(name: String, isBack: Boolean, go: (() -> Unit)?) = IconButton({ go?.invoke() }, enabled = go != null) { Icon(painterResource(R.drawable.ic_next), name, Modifier.rotate(if (isBack) 180f else 0f).size(24.dp)) }

/** What is shown, between the ways to what is before and after. */
@Composable
fun Steps(title: String, note: String, beforeName: String, afterName: String, slides: Slides) = Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
    Arrow(beforeName, true, slides.before)
    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
        OneLine(title, style = MaterialTheme.typography.titleLarge)
        OneLine(note, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
    }
    Arrow(afterName, false, slides.after)
}

/** Pages side by side, with their [names] above: a tap on a name or a slide shows one. */
@Composable
fun Sides(names: List<String>, modifier: Modifier = Modifier, pager: PagerState = rememberPagerState { names.size }, page: @Composable (Int) -> Unit) = Column(modifier) {
    val scope = rememberCoroutineScope()
    Box(Modifier.padding(horizontal = 16.dp)) { Segments(names.indices.toList(), pager.targetPage, { names[it] }) { scope.launch { pager.animateScrollToPage(it) } } }
    HorizontalPager(pager, Modifier.fillMaxSize(), verticalAlignment = Alignment.Top) { page(it) }
}
