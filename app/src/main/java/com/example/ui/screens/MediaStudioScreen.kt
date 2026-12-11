package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.ImageAspectOption
import com.example.ui.components.GoldShimmerPlaceholder
import com.example.ui.components.MediaUtils
import com.example.ui.components.StudioTopBar
import com.example.ui.theme.BrightGold
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.LuminousViolet
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.PurpleContainer
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.RoyalPurple
import com.example.viewmodel.ImageGenState
import com.example.viewmodel.StoryboardState
import com.example.viewmodel.StudiosViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MediaStudioScreen(
    viewModel: StudiosViewModel,
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val imageGenState by viewModel.imageGenState.collectAsStateWithLifecycle()
    val storyboardState by viewModel.storyboardState.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) }

    // Image tab state
    var imagePrompt by remember { mutableStateOf("") }
    var aspectOption by remember { mutableStateOf(ImageAspectOption.SQUARE) }
    var referenceBitmap by remember { mutableStateOf<Bitmap?>(null) }

    // Video storyboard tab state
    var videoIdea by remember { mutableStateOf("") }
    var videoStyle by remember { mutableStateOf("سينمائي فاخر") }
    val videoStyles = listOf("سينمائي فاخر", "إعلاني سريع", "وثائقي تقني", "ثلاثي الأبعاد")

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) {
                referenceBitmap = MediaUtils.decodeScaledBitmap(context, uri)
            }
        }
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        StudioTopBar(
            title = "استوديو الصور والفيديو",
            subtitle = "توليد وتعديل الصور • تصميم مشاهد الفيديو",
            onBack = onBack
        )

        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = ObsidianSurface,
            contentColor = RoyalGold,
            indicator = { tabPositions ->
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                    color = RoyalGold
                )
            }
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("إنشاء الصور", fontWeight = FontWeight.SemiBold) },
                icon = { Icon(Icons.Rounded.Image, contentDescription = null) }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("مخرج الفيديو", fontWeight = FontWeight.SemiBold) },
                icon = { Icon(Icons.Rounded.MovieCreation, contentDescription = null) }
            )
        }

        if (selectedTab == 0) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    OutlinedTextField(
                        value = imagePrompt,
                        onValueChange = { imagePrompt = it },
                        label = { Text("وصف الصورة المطلوبة أو التعديل") },
                        placeholder = { Text("مثال: مدينة مستقبلية عربية ليلاً بإضاءة ذهبية وبنفسجية") },
                        minLines = 3,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = RoyalGold,
                            unfocusedBorderColor = ObsidianBorder,
                            focusedContainerColor = ObsidianSurface,
                            unfocusedContainerColor = ObsidianSurface
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("image_prompt_input")
                    )
                }

                item {
                    Text(
                        text = "نسبة العرض إلى الارتفاع",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ImageAspectOption.entries.forEach { option ->
                            FilterChip(
                                selected = aspectOption == option,
                                onClick = { aspectOption = option },
                                label = { Text(option.labelArabic) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = GoldContainer,
                                    selectedLabelColor = BrightGold
                                )
                            )
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = {
                                imagePicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            border = BorderStroke(1.dp, ObsidianBorder),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, tint = LuminousViolet)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (referenceBitmap == null) "صورة مرجعية (اختياري)" else "تغيير الصورة",
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        if (referenceBitmap != null) {
                            OutlinedButton(
                                onClick = { referenceBitmap = null },
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "إزالة", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }

                    if (referenceBitmap != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Image(
                            bitmap = referenceBitmap!!.asImageBitmap(),
                            contentDescription = "صورة مرجعية للتعديل",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(96.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                    }
                }

                item {
                    Button(
                        onClick = {
                            viewModel.generateImage(imagePrompt, aspectOption, referenceBitmap)
                        },
                        enabled = imagePrompt.isNotBlank() && imageGenState !is ImageGenState.Loading,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RoyalGold,
                            contentColor = ObsidianBlack
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("generate_image_button")
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (referenceBitmap != null) "تعديل الصورة بالذكاء الاصطناعي" else "توليد الصورة الآن",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                item {
                    when (val state = imageGenState) {
                        is ImageGenState.Idle -> {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = ObsidianSurface,
                                border = BorderStroke(1.dp, ObsidianBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "اكتب وصفاً تفصيلياً بالعربية أو الإنجليزية وسيتولى محرك Nano Banana رسم الصورة خلال 30–60 ثانية.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(18.dp)
                                )
                            }
                        }

                        is ImageGenState.Loading -> {
                            GoldShimmerPlaceholder(label = "جارٍ رسم الصورة بدقة عالية (قد يستغرق 30-60 ثانية)...")
                        }

                        is ImageGenState.Error -> {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = state.message,
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }

                        is ImageGenState.Success -> {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = ObsidianSurface,
                                border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Image(
                                        bitmap = state.bitmap.asImageBitmap(),
                                        contentDescription = "الصورة المولدة",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Button(
                                            onClick = {
                                                val ok = MediaUtils.saveBitmapToGallery(context, state.bitmap)
                                                onShowMessage(if (ok) "تم حفظ الصورة في المعرض" else "تعذر حفظ الصورة")
                                            },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = RoyalGold,
                                                contentColor = ObsidianBlack
                                            ),
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.weight(1f).height(48.dp)
                                        ) {
                                            Icon(Icons.Rounded.Download, contentDescription = null)
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("تنزيل للمعرض", fontWeight = FontWeight.Bold)
                                        }

                                        OutlinedButton(
                                            onClick = {
                                                viewModel.saveCreationToCloud(
                                                    creationType = "image",
                                                    title = state.prompt.take(60),
                                                    prompt = state.prompt,
                                                    resultSummary = "تم إنشاء صورة بنجاح (${aspectOption.labelArabic})"
                                                )
                                            },
                                            border = BorderStroke(1.dp, RoyalPurple),
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.weight(1f).height(48.dp)
                                        ) {
                                            Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, tint = LuminousViolet)
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("حفظ الوصف", color = LuminousViolet)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Video Storyboard & Keyframes Tab
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    OutlinedTextField(
                        value = videoIdea,
                        onValueChange = { videoIdea = it },
                        label = { Text("فكرة الفيديو والموضوع") },
                        placeholder = { Text("مثال: فيديو تعريفي عن رحلة استكشاف الفضاء العربية") },
                        minLines = 3,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = RoyalPurple,
                            unfocusedBorderColor = ObsidianBorder,
                            focusedContainerColor = ObsidianSurface,
                            unfocusedContainerColor = ObsidianSurface
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("video_idea_input")
                    )
                }

                item {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        videoStyles.forEach { st ->
                            FilterChip(
                                selected = videoStyle == st,
                                onClick = { videoStyle = st },
                                label = { Text(st) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PurpleContainer,
                                    selectedLabelColor = LuminousViolet
                                )
                            )
                        }
                    }
                }

                item {
                    Button(
                        onClick = { viewModel.generateVideoStoryboard(videoIdea, videoStyle) },
                        enabled = videoIdea.isNotBlank() && storyboardState !is StoryboardState.Loading,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RoyalPurple,
                            contentColor = MaterialTheme.colorScheme.onSecondary
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("generate_video_storyboard_button")
                    ) {
                        Icon(Icons.Rounded.Videocam, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("تصميم سيناريو ومشاهد الفيديو", fontWeight = FontWeight.Bold)
                    }
                }

                when (val state = storyboardState) {
                    is StoryboardState.Idle -> {
                        item {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = ObsidianSurface,
                                border = BorderStroke(1.dp, ObsidianBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "يصمم مخرج الفيديو الذكي تسلسلاً متكاملاً من المشاهد مع التعليق الصوتي وزوايا الكاميرا وإمكانية توليد لقطات بصرية لكل مشهد.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(18.dp)
                                )
                            }
                        }
                    }

                    is StoryboardState.Loading -> {
                        item {
                            GoldShimmerPlaceholder(label = "جارٍ إخراج السيناريو وتقسيم المشاهد...")
                        }
                    }

                    is StoryboardState.Error -> {
                        item {
                            Text(
                                text = state.message,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }

                    is StoryboardState.Success -> {
                        val sb = state.storyboard
                        item {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = PurpleContainer.copy(alpha = 0.45f),
                                border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = sb.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = BrightGold,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${sb.style} • المدة الإجمالية: ${sb.totalDurationSeconds} ثانية",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            val summary = sb.scenes.joinToString("\n\n") { sc ->
                                                "المشهد ${sc.sceneNumber} (${sc.durationSeconds}ث - ${sc.cameraAngle}):\n${sc.narrationArabic}"
                                            }
                                            viewModel.saveCreationToCloud(
                                                creationType = "video_storyboard",
                                                title = sb.title,
                                                prompt = videoIdea,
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

                        if (state.keyframeError != null) {
                            item {
                                Text(
                                    text = state.keyframeError,
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }

                        itemsIndexed(sb.scenes, key = { idx, sc -> "${idx}_${sc.sceneNumber}" }) { _, scene ->
                            val keyframe = state.sceneKeyframes[scene.sceneNumber]
                            val isGeneratingScene = state.loadingSceneNumber == scene.sceneNumber
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = ObsidianSurface,
                                border = BorderStroke(1.dp, ObsidianBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "المشهد ${scene.sceneNumber}",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = RoyalGold,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${scene.durationSeconds} ثوانٍ • ${scene.cameraAngle}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = LuminousViolet
                                        )
                                    }

                                    Text(
                                        text = "التعليق الصوتي: ${scene.narrationArabic}",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )

                                    Text(
                                        text = "الوصف البصري: ${scene.visualPrompt}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )

                                    if (keyframe != null) {
                                        Image(
                                            bitmap = keyframe.asImageBitmap(),
                                            contentDescription = "إطار المشهد ${scene.sceneNumber}",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(190.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                        )
                                    } else {
                                        OutlinedButton(
                                            onClick = {
                                                viewModel.generateKeyframeForScene(scene.sceneNumber, scene.visualPrompt)
                                            },
                                            enabled = state.loadingSceneNumber == null,
                                            border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.55f)),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.height(44.dp)
                                        ) {
                                            if (isGeneratingScene) {
                                                CircularProgressIndicator(
                                                    color = RoyalGold,
                                                    strokeWidth = 2.dp,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text("جارٍ توليد اللقطة...", color = BrightGold)
                                            } else {
                                                Icon(Icons.Rounded.Image, contentDescription = null, tint = RoyalGold, modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("توليد لقطة بصرية للمشهد", color = BrightGold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
