package com.umain.parallax

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.umain.parallax.ui.theme.ParallaxTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ParallaxTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    ParallaxScreen(
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}
@Composable
fun Modifier.parallaxHeader(
    listState: LazyListState,
    headerHeightDp: Dp,
    maxStretchFactor: Float = 3.0f,
    pullMultiplier: Float = 1.5f,
    onHeightChanged: (Dp) -> Unit
): Modifier {
    val density = LocalDensity.current
    val coroutineScope = rememberCoroutineScope()
    val headerHeightPx = with(density) { headerHeightDp.toPx() }
    val currentHeaderHeightPx = remember { Animatable(headerHeightPx) }

    onHeightChanged(with(density) { currentHeaderHeightPx.value.toDp() })

    val nestedScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val delta = available.y

                if (delta < 0 && listState.firstVisibleItemIndex == 0 && currentHeaderHeightPx.value > headerHeightPx) {
                    val newHeight = (currentHeaderHeightPx.value + delta).coerceAtLeast(headerHeightPx)
                    val consumedDelta = newHeight - currentHeaderHeightPx.value
                    coroutineScope.launch { currentHeaderHeightPx.snapTo(newHeight) }
                    return Offset(0f, consumedDelta)
                }

                if (delta > 0 && listState.firstVisibleItemIndex == 0) {
                    val newHeight = (currentHeaderHeightPx.value + delta * pullMultiplier)
                        .coerceAtMost(headerHeightPx * maxStretchFactor)
                    coroutineScope.launch { currentHeaderHeightPx.snapTo(newHeight) }
                    return Offset(0f, delta)
                }

                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (currentHeaderHeightPx.value > headerHeightPx) {
                    currentHeaderHeightPx.animateTo(
                        targetValue = headerHeightPx,
                        animationSpec = spring(
                            stiffness = Spring.StiffnessMediumLow,
                            dampingRatio = Spring.DampingRatioMediumBouncy
                        )
                    )
                }
                return super.onPreFling(available)
            }
        }
    }

    return this.nestedScroll(nestedScrollConnection)
}

@Composable
fun ParallaxScreen(modifier: Modifier) {
    val listState = rememberLazyListState()
    val baseHeaderHeight = 210.dp
    var headerHeight by remember { mutableStateOf(baseHeaderHeight) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .parallaxHeader(
                listState = listState,
                headerHeightDp = baseHeaderHeight,
                onHeightChanged = { headerHeight = it }
            )
    ) {
        Image(
            painter = painterResource(R.drawable.ic_launcher_foreground),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .height(headerHeight)
                .fillMaxWidth()
                .clipToBounds()
        )

        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(top = headerHeight)
        ) {
            items(50) { index ->
                Text(
                    text = "Item #$index",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(80.dp)
                        .background(Color.White)
                        .padding(16.dp)
                )
            }
        }
    }
}