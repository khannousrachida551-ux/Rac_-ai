package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.GoldShimmerPlaceholder
import com.example.ui.components.StudioTextOutputCard
import com.example.ui.components.StudioTopBar
import com.example.ui.theme.BrightGold
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.LuminousViolet
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.PurpleContainer
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.RoyalPurple
import com.example.viewmodel.QuizGenState
import com.example.viewmodel.StudioTextState
import com.example.viewmodel.StudiosViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EducationQuizScreen(
    viewModel: StudiosViewModel,
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    BackHandler(onBack = onBack)

    val tutorState by viewModel.tutorState.collectAsStateWithLifecycle()
    val quizState by viewModel.quizState.collectAsStateWithLifecycle()

    var modeTab by remember { mutableIntStateOf(0) } // 0 = Interactive Quiz, 1 = Tutor Explanation
    var topic by remember { mutableStateOf("") }
    val levels = listOf("مبتدئ / مدرسة", "جامعي", "متقدم / احترافي")
    var selectedLevel by remember { mutableStateOf(levels.first()) }

    val selectedAnswers = remember { mutableStateMapOf<Int, Int>() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        StudioTopBar(
            title = "التعليم والاختبارات",
            subtitle = "اختبارات تفاعلية ذكية • شرح المفاهيم ببساطة",
            onBack = onBack
        )

        TabRow(
            selectedTabIndex = modeTab,
            containerColor = ObsidianSurface,
            contentColor = RoyalGold,
            indicator = { tabPositions ->
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(tabPositions[modeTab]),
                    color = RoyalPurple
                )
            }
        ) {
            Tab(
                selected = modeTab == 0,
                onClick = { modeTab = 0 },
                text = { Text("اختبار تفاعلي", fontWeight = FontWeight.SemiBold) },
                icon = { Icon(Icons.Rounded.Quiz, contentDescription = null) }
            )
            Tab(
                selected = modeTab == 1,
                onClick = { modeTab = 1 },
                text = { Text("شرح تعليمي", fontWeight = FontWeight.SemiBold) },
                icon = { Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null) }
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                OutlinedTextField(
                    value = topic,
                    onValueChange = { topic = it },
                    label = { Text("الموضوع أو المادة الدراسية") },
                    placeholder = { Text("مثال: أساسيات لغة Kotlin أو الفيزياء الفلكية أو قواعد اللغة العربية") },
                    minLines = 2,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = RoyalGold,
                        unfocusedBorderColor = ObsidianBorder,
                        focusedContainerColor = ObsidianSurface,
                        unfocusedContainerColor = ObsidianSurface
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("education_topic_input")
                )
            }

            item {
                Text(
                    text = "المستوى الدراسي",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    levels.forEach { lvl ->
                        FilterChip(
                            selected = selectedLevel == lvl,
                            onClick = { selectedLevel = lvl },
                            label = { Text(lvl) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = PurpleContainer,
                                selectedLabelColor = LuminousViolet
                            )
                        )
                    }
                }
            }

            if (modeTab == 0) {
                item {
                    Button(
                        onClick = {
                            selectedAnswers.clear()
                            viewModel.generateQuiz(topic, selectedLevel)
                        },
                        enabled = topic.isNotBlank() && quizState !is QuizGenState.Loading,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RoyalGold,
                            contentColor = ObsidianBlack
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("generate_quiz_button")
                    ) {
                        Icon(Icons.Rounded.Quiz, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("إنشاء اختبار من 5 أسئلة", fontWeight = FontWeight.Bold)
                    }
                }

                when (val qState = quizState) {
                    is QuizGenState.Idle -> {
                        item {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = ObsidianSurface,
                                border = BorderStroke(1.dp, ObsidianBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "اكتب أي موضوع تعليمي وسينشئ لك Gemini اختباراً تفاعلياً مع تصحيح فوري وشرح لكل إجابة.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(18.dp)
                                )
                            }
                        }
                    }

                    is QuizGenState.Loading -> {
                        item {
                            GoldShimmerPlaceholder(label = "جارٍ إعداد أسئلة الاختبار التفاعلي...")
                        }
                    }

                    is QuizGenState.Error -> {
                        item {
                            Text(
                                text = qState.message,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }

                    is QuizGenState.Success -> {
                        val quiz = qState.quiz
                        val answeredCount = selectedAnswers.size
                        val correctCount = quiz.questions.indices.count { idx ->
                            selectedAnswers[idx] == quiz.questions[idx].correctIndex
                        }

                        item {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = GoldContainer.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.6f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = quiz.topic,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = BrightGold,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "النتيجة الحالية: $correctCount / ${quiz.questions.size} (تمت الإجابة على $answeredCount)",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            val summary = "النتيجة: $correctCount/${quiz.questions.size}\n\n" +
                                                quiz.questions.mapIndexed { i, q ->
                                                    "${i + 1}. ${q.question}\nالإجابة الصحيحة: ${q.options.getOrNull(q.correctIndex).orEmpty()}"
                                                }.joinToString("\n\n")
                                            viewModel.saveCreationToCloud(
                                                creationType = "quiz",
                                                title = "اختبار: ${quiz.topic}",
                                                prompt = topic,
                                                resultSummary = summary
                                            )
                                        },
                                        border = BorderStroke(1.dp, RoyalGold),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text("حفظ", color = BrightGold)
                                    }
                                }
                            }
                        }

                        itemsIndexed(quiz.questions) { qIdx, q ->
                            val chosen = selectedAnswers[qIdx]
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = ObsidianSurface,
                                border = BorderStroke(1.dp, ObsidianBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = "السؤال ${qIdx + 1}: ${q.question}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.SemiBold
                                    )

                                    q.options.forEachIndexed { optIdx, optText ->
                                        val isChosen = chosen == optIdx
                                        val isCorrectOption = optIdx == q.correctIndex
                                        val borderColor = when {
                                            chosen == null -> ObsidianBorder
                                            isCorrectOption -> EmeraldSuccess
                                            isChosen -> MaterialTheme.colorScheme.error
                                            else -> ObsidianBorder.copy(alpha = 0.4f)
                                        }
                                        val bgColor = when {
                                            chosen == null -> ObsidianElevated
                                            isCorrectOption -> EmeraldSuccess.copy(alpha = 0.14f)
                                            isChosen -> MaterialTheme.colorScheme.error.copy(alpha = 0.14f)
                                            else -> ObsidianElevated.copy(alpha = 0.6f)
                                        }

                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = bgColor,
                                            border = BorderStroke(1.dp, borderColor),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable(enabled = chosen == null) {
                                                    selectedAnswers[qIdx] = optIdx
                                                }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = optText,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                if (chosen != null) {
                                                    if (isCorrectOption) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.CheckCircle,
                                                            contentDescription = "إجابة صحيحة",
                                                            tint = EmeraldSuccess,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    } else if (isChosen) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Cancel,
                                                            contentDescription = "إجابة خاطئة",
                                                            tint = MaterialTheme.colorScheme.error,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    if (chosen != null && q.explanation.isNotBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = PurpleContainer.copy(alpha = 0.4f),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = "التوضيح: ${q.explanation}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = LuminousViolet,
                                                modifier = Modifier.padding(12.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                item {
                    Button(
                        onClick = { viewModel.explainTopic(topic, selectedLevel) },
                        enabled = topic.isNotBlank() && tutorState !is StudioTextState.Loading,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RoyalPurple,
                            contentColor = MaterialTheme.colorScheme.onSecondary
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("explain_topic_button")
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("اشرح لي هذا الموضوع", fontWeight = FontWeight.Bold)
                    }
                }

                item {
                    StudioTextOutputCard(
                        state = tutorState,
                        idleHint = "اكتب المفهوم أو الدرس الذي تود فهمه وسأشرحه لك بأمثلة واضحة.",
                        loadingLabel = "جارٍ إعداد الشرح التعليمي...",
                        onCopied = { onShowMessage("تم نسخ الشرح") },
                        onSaveClick = { result ->
                            viewModel.saveCreationToCloud(
                                creationType = "writing",
                                title = "شرح: $topic",
                                prompt = topic,
                                resultSummary = result
                            )
                        }
                    )
                }
            }
        }
    }
}
