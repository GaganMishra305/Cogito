package com.cogito.app.ui.screens.review

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FilterHdr
import androidx.compose.material.icons.filled.KeyboardDoubleArrowRight
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cogito.app.model.ReviewQuality
import com.cogito.app.ui.components.FlashCardView
import com.cogito.app.ui.components.MountainVisual
import com.cogito.app.ui.theme.AgainColor
import com.cogito.app.ui.theme.EasyColor
import com.cogito.app.ui.theme.GoodColor
import com.cogito.app.ui.theme.HardColor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReviewScreen(
    viewModel: ReviewViewModel,
    onNavigateBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = state.deck?.title ?: "Review",
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (!state.isCompleted && state.queue.isNotEmpty()) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.padding(end = 12.dp)
                        ) {
                            Text(
                                text = "${state.currentIndex + 1} / ${state.queue.size}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (state.isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center),
                    color = MaterialTheme.colorScheme.primary
                )
            } else if (state.isCompleted) {
                // Completed State
                ReviewCompletedView(
                    deckTitle = state.deck?.title ?: "Deck",
                    reviewedCount = state.reviewedCountThisSession,
                    coveragePercent = state.deck?.coveragePercent ?: 0f,
                    isStudyAhead = state.isStudyAheadMode,
                    onStudyAhead = viewModel::enableStudyAhead,
                    onReturnHome = onNavigateBack
                )
            } else {
                val currentCard = state.queue.getOrNull(state.currentIndex)
                if (currentCard != null) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Sleek Left-to-Right Animated Progress Bar (No confusing right-side dots)
                        val targetProgress = if (state.queue.isNotEmpty()) {
                            ((state.currentIndex + 1).toFloat() / state.queue.size.toFloat()).coerceIn(0f, 1f)
                        } else 0f

                        val animatedProgress by animateFloatAsState(
                            targetValue = targetProgress,
                            animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
                            label = "reviewProgress"
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(animatedProgress)
                                    .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(3.dp))
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Interactive 3D Card
                        FlashCardView(
                            card = currentCard,
                            isFlipped = state.isFlipped,
                            onFlip = viewModel::flipCard,
                            modifier = Modifier.weight(1f)
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        // Bottom Actions: Tap to flip OR SM-2 Recall Rating Buttons
                        AnimatedContent(
                            targetState = state.isFlipped,
                            label = "actionButtons"
                        ) { isFlipped ->
                            if (!isFlipped) {
                                Button(
                                    onClick = viewModel::flipCard,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary
                                    )
                                ) {
                                    Text(
                                        text = "Show Answer",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp
                                    )
                                }
                            } else {
                                // 4 SM-2 rating buttons
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Sm2RatingButton(
                                        quality = ReviewQuality.AGAIN,
                                        label = "Again",
                                        color = AgainColor,
                                        modifier = Modifier.weight(1f),
                                        onClick = { viewModel.rateRecall(ReviewQuality.AGAIN) }
                                    )
                                    Sm2RatingButton(
                                        quality = ReviewQuality.HARD,
                                        label = "Hard",
                                        color = HardColor,
                                        modifier = Modifier.weight(1f),
                                        onClick = { viewModel.rateRecall(ReviewQuality.HARD) }
                                    )
                                    Sm2RatingButton(
                                        quality = ReviewQuality.GOOD,
                                        label = "Good",
                                        color = GoodColor,
                                        modifier = Modifier.weight(1f),
                                        onClick = { viewModel.rateRecall(ReviewQuality.GOOD) }
                                    )
                                    Sm2RatingButton(
                                        quality = ReviewQuality.EASY,
                                        label = "Easy",
                                        color = EasyColor,
                                        modifier = Modifier.weight(1f),
                                        onClick = { viewModel.rateRecall(ReviewQuality.EASY) }
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun Sm2RatingButton(
    quality: ReviewQuality,
    label: String,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = modifier.height(52.dp),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = color.copy(alpha = 0.15f),
            contentColor = color
        ),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(4.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = label,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = color
            )
        }
    }
}

@Composable
private fun ReviewCompletedView(
    deckTitle: String,
    reviewedCount: Int,
    coveragePercent: Float,
    isStudyAhead: Boolean,
    onStudyAhead: () -> Unit,
    onReturnHome: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
            modifier = Modifier.size(80.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.Celebration,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(44.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "Climb Complete!",
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = if (reviewedCount > 0) {
                "You mastered $reviewedCount cards in '$deckTitle' today. SM-2 has scheduled your next optimal review intervals."
            } else {
                "No cards are due for review in '$deckTitle' right now! You're completely caught up."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            lineHeight = 22.sp
        )

        Spacer(modifier = Modifier.height(32.dp))

        Button(
            onClick = onReturnHome,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
        ) {
            Icon(Icons.Default.Check, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Return to Library", fontWeight = FontWeight.Bold)
        }

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedButton(
            onClick = onStudyAhead,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Icon(Icons.Default.KeyboardDoubleArrowRight, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Study Ahead (Review All Cards)")
        }
    }
}
