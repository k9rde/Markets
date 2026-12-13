package com.example.ui.screens

import android.content.Context
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.ApkInstallCheck
import com.example.data.ApkInstallStatus
import com.example.data.AppUpdateRelease
import com.example.data.AppUpdateService
import com.example.data.AppUpdateUiState
import java.io.File

@Composable
fun AppUpdateDialog(
    state: AppUpdateUiState,
    onDismiss: () -> Unit,
    onCheckAgain: () -> Unit,
    onStartDownload: (AppUpdateRelease) -> Unit,
    onCancelDownload: () -> Unit,
    onAutoInstallHandled: () -> Unit
) {
    val context = LocalContext.current
    val isDark = isAppInDarkSurface()
    val emerald = if (isDark) Color(0xFF34D399) else Color(0xFF047857)
    val sky = if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7)

    var needsUnknownSourcesPermission by remember { mutableStateOf(false) }

    fun launchApkInstaller(apkFilePath: String) {
        val apkFile = File(apkFilePath)
        if (!apkFile.exists()) {
            Toast.makeText(context, "ملف التحديث غير موجود، يرجى إعادة التنزيل", Toast.LENGTH_SHORT).show()
            return
        }
        if (!AppUpdateService.canInstallUnknownApps(context)) {
            needsUnknownSourcesPermission = true
            return
        }
        needsUnknownSourcesPermission = false
        val intent = AppUpdateService.buildInstallApkIntent(context, apkFile)
        if (intent != null) {
            runCatching {
                context.startActivity(intent)
            }.onFailure {
                Toast.makeText(context, "تعذر فتح مثبت التطبيقات على هذا الجهاز", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val installPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        val readyState = state as? AppUpdateUiState.ReadyToInstall
        if (readyState != null && AppUpdateService.canInstallUnknownApps(context)) {
            needsUnknownSourcesPermission = false
            launchApkInstaller(readyState.apkFilePath)
        }
    }

    val installCheck: ApkInstallCheck? = remember(state) {
        if (state is AppUpdateUiState.ReadyToInstall) {
            AppUpdateService.inspectDownloadedApk(context, File(state.apkFilePath))
        } else {
            null
        }
    }

    LaunchedEffect(state, installCheck) {
        if (state is AppUpdateUiState.ReadyToInstall && state.autoPromptPending) {
            onAutoInstallHandled()
            if (installCheck?.status == ApkInstallStatus.COMPATIBLE) {
                launchApkInstaller(state.apkFilePath)
            }
        } else if (state !is AppUpdateUiState.ReadyToInstall) {
            needsUnknownSourcesPermission = false
        }
    }

    val dismissible = state !is AppUpdateUiState.Downloading

    Dialog(
        onDismissRequest = { if (dismissible) onDismiss() },
        properties = DialogProperties(
            dismissOnBackPress = dismissible,
            dismissOnClickOutside = dismissible,
            usePlatformDefaultWidth = false
        )
    ) {
        LiquidGlassPanel(
            cornerRadius = 28.dp,
            tintColor = when (state) {
                is AppUpdateUiState.Error -> MaterialTheme.colorScheme.error
                is AppUpdateUiState.ReadyToInstall,
                is AppUpdateUiState.UpToDate -> emerald
                else -> sky
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .testTag("app_update_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        val iconBg = when (state) {
                            is AppUpdateUiState.Error -> MaterialTheme.colorScheme.error
                            is AppUpdateUiState.ReadyToInstall,
                            is AppUpdateUiState.UpToDate -> emerald
                            else -> sky
                        }
                        Box(
                            modifier = Modifier.size(44.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_aswaqi_launcher_1795813580910),
                                contentDescription = "أسواقي",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .border(1.dp, iconBg.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                            )
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(iconBg)
                            ) {
                                Icon(
                                    imageVector = when (state) {
                                        is AppUpdateUiState.ReadyToInstall -> Icons.Filled.InstallMobile
                                        is AppUpdateUiState.UpToDate -> Icons.Filled.CheckCircle
                                        is AppUpdateUiState.Error -> Icons.Filled.ErrorOutline
                                        is AppUpdateUiState.Downloading -> Icons.Filled.Download
                                        else -> Icons.Filled.SystemUpdate
                                    },
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }

                        Column {
                            Text(
                                text = when (state) {
                                    is AppUpdateUiState.Checking -> "التحقق من التحديثات"
                                    is AppUpdateUiState.UpToDate -> "التطبيق محدّث بالكامل"
                                    is AppUpdateUiState.UpdateAvailable -> "تحديث جديد متوفر"
                                    is AppUpdateUiState.Downloading -> "جاري تنزيل التحديث..."
                                    is AppUpdateUiState.ReadyToInstall -> "اكتمل التنزيل وجاهز للتثبيت"
                                    is AppUpdateUiState.Error -> "تعذر إكمال التحديث"
                                    AppUpdateUiState.Idle -> "تحديثات أسواقي"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "الإصدار المثبت حالياً: v${AppUpdateService.currentAppVersionName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (dismissible) {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("update_dialog_close")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "إغلاق"
                            )
                        }
                    }
                }

                when (state) {
                    AppUpdateUiState.Idle,
                    AppUpdateUiState.Checking -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 18.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(
                                strokeWidth = 2.8.dp,
                                color = sky,
                                modifier = Modifier.size(26.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "جاري البحث عن أحدث إصدار وتفاصيل التحديث...",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }

                    is AppUpdateUiState.UpToDate -> {
                        Surface(
                            color = emerald.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, emerald.copy(alpha = 0.30f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = emerald,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "أنت تستخدم أحدث نسخة من أسواقي (v${state.currentVersion}).",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = emerald
                                )
                            }
                        }

                        ChangelogNotesCard(
                            title = "ما تم إضافته أو تحديثه في هذا الإصدار",
                            notes = state.latestRelease?.changelogLines
                                ?.takeIf { it.isNotEmpty() }
                                ?: AppUpdateService.currentVersionChangelog,
                            accentColor = sky
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onCheckAgain,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("فحص مجدداً")
                            }
                            Button(
                                onClick = onDismiss,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Text("حسناً")
                            }
                        }
                    }

                    is AppUpdateUiState.UpdateAvailable -> {
                        UpdateMetaPills(
                            currentVersion = state.currentVersion,
                            release = state.release,
                            accentColor = sky
                        )

                        ChangelogNotesCard(
                            title = "ما تم إضافته أو تحديثه",
                            notes = state.release.changelogLines,
                            accentColor = emerald
                        )

                        Text(
                            text = "سيتم التحديث مع الاحتفاظ بكامل بيانات المخزون والديون والمصروفات والإعدادات دون حذف.",
                            style = MaterialTheme.typography.labelSmall,
                            color = emerald
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            TextButton(
                                onClick = onDismiss,
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("لاحقاً")
                            }
                            Button(
                                onClick = { onStartDownload(state.release) },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = sky,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("start_direct_update_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Download,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "تحديث مباشر الآن",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    is AppUpdateUiState.Downloading -> {
                        UpdateMetaPills(
                            currentVersion = AppUpdateService.currentAppVersionName,
                            release = state.release,
                            accentColor = sky
                        )

                        val animatedProgress by animateFloatAsState(
                            targetValue = (state.progressPercent / 100f).coerceIn(0f, 1f),
                            animationSpec = tween(durationMillis = 140),
                            label = "update_download_progress"
                        )

                        Surface(
                            color = sky.copy(alpha = 0.10f),
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, sky.copy(alpha = 0.28f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "جاري تنزيل التحديث داخل التطبيق",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "${state.progressPercent}%",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = sky,
                                        modifier = Modifier.testTag("update_progress_percent")
                                    )
                                }

                                LinearProgressIndicator(
                                    progress = { animatedProgress },
                                    color = sky,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(10.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .testTag("update_progress_bar")
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "تم تنزيل ${AppUpdateService.formatBytesMb(state.downloadedBytes)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    val totalText = if (state.totalBytes > 0L) {
                                        AppUpdateService.formatBytesMb(state.totalBytes)
                                    } else {
                                        "جاري الحساب..."
                                    }
                                    Text(
                                        text = "الحجم الكلي: $totalText",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        ChangelogNotesCard(
                            title = "ما تم إضافته أو تحديثه",
                            notes = state.release.changelogLines,
                            accentColor = emerald
                        )

                        OutlinedButton(
                            onClick = onCancelDownload,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("cancel_update_download_button")
                        ) {
                            Text("إلغاء التنزيل")
                        }
                    }

                    is AppUpdateUiState.ReadyToInstall -> {
                        val checkStatus = installCheck?.status ?: ApkInstallStatus.COMPATIBLE
                        val hasBlockingMismatch = checkStatus != ApkInstallStatus.COMPATIBLE

                        Surface(
                            color = if (hasBlockingMismatch) {
                                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f)
                            } else {
                                emerald.copy(alpha = 0.14f)
                            },
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(
                                1.dp,
                                if (hasBlockingMismatch) {
                                    MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
                                } else {
                                    emerald.copy(alpha = 0.35f)
                                }
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                when (checkStatus) {
                                    ApkInstallStatus.SIGNATURE_MISMATCH -> {
                                        Text(
                                            text = "تعارض في توقيع النسخة القديمة المثبتة",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.error
                                        )
                                        Text(
                                            text = "النسخة المثبتة على هاتفك حالياً بُنيت بتوقيع مختلف عن التحديث الجديد، لذلك سيرفض أندرويد استبدالها مباشرة برسالة «التطبيق ليس مثبتاً». احذف النسخة القديمة لمرة واحدة فقط، وبعدها ستعمل جميع التحديثات القادمة تلقائياً بدون حذف.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    ApkInstallStatus.VERSION_DOWNGRADE -> {
                                        Text(
                                            text = "رقم الإصدار الأحدث غير مطابق للنسخة المثبتة",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.error
                                        )
                                        Text(
                                            text = "النسخة المثبتة حالياً برقم بنية (${installCheck?.installedVersionCode ?: 0}) أحدث أو مساوية للملف الذي تم تنزيله (${installCheck?.archiveVersionCode ?: 0}).",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    ApkInstallStatus.PACKAGE_MISMATCH,
                                    ApkInstallStatus.INVALID_ARCHIVE -> {
                                        Text(
                                            text = "ملف التحديث غير متوافق أو غير مكتمل",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.error
                                        )
                                        Text(
                                            text = "تعذر التحقق من سلامة ملف APK الذي تم تنزيله. اضغط إعادة التنزيل للحصول على نسخة سليمة.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    ApkInstallStatus.COMPATIBLE -> {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "اكتمل تنزيل التحديث وجاهز للتثبيت ✓",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = emerald
                                            )
                                            Text(
                                                text = "100%",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = emerald
                                            )
                                        }

                                        LinearProgressIndicator(
                                            progress = { 1f },
                                            color = emerald,
                                            trackColor = emerald.copy(alpha = 0.2f),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(8.dp)
                                                .clip(RoundedCornerShape(6.dp))
                                        )

                                        Text(
                                            text = "تبقى جميع بيانات المخزون والديون والمصروفات والإعدادات محفوظة بالكامل.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = emerald
                                        )

                                        if (needsUnknownSourcesPermission) {
                                            HorizontalDivider(color = emerald.copy(alpha = 0.25f))
                                            Row(
                                                verticalAlignment = Alignment.Top,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Security,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Text(
                                                    text = "يطلب نظام أندرويد السماح بتثبيت التحديث من داخل تطبيق أسواقي لمرة واحدة فقط. اضغط «السماح بالتثبيت» ثم فعّل الخيار.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        ChangelogNotesCard(
                            title = "ما تم إضافته أو تحديثه",
                            notes = state.release.changelogLines,
                            accentColor = emerald
                        )

                        when (checkStatus) {
                            ApkInstallStatus.SIGNATURE_MISMATCH -> {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        TextButton(
                                            onClick = onDismiss,
                                            modifier = Modifier.height(50.dp)
                                        ) {
                                            Text("لاحقاً")
                                        }
                                        Button(
                                            onClick = {
                                                runCatching {
                                                    context.startActivity(
                                                        AppUpdateService.buildUninstallSelfIntent(context)
                                                    )
                                                }
                                            },
                                            shape = RoundedCornerShape(16.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = MaterialTheme.colorScheme.error,
                                                contentColor = MaterialTheme.colorScheme.onError
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(50.dp)
                                                .testTag("uninstall_conflicting_version_button")
                                        ) {
                                            Text("إلغاء تثبيت النسخة القديمة", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = { launchApkInstaller(state.apkFilePath) },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(46.dp)
                                    ) {
                                        Text("محاولة التثبيت على أي حال")
                                    }
                                }
                            }
                            ApkInstallStatus.VERSION_DOWNGRADE,
                            ApkInstallStatus.PACKAGE_MISMATCH,
                            ApkInstallStatus.INVALID_ARCHIVE -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    TextButton(
                                        onClick = onDismiss,
                                        modifier = Modifier.height(50.dp)
                                    ) {
                                        Text("لاحقاً")
                                    }
                                    Button(
                                        onClick = { onStartDownload(state.release) },
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(50.dp)
                                    ) {
                                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("إعادة التنزيل", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                            ApkInstallStatus.COMPATIBLE -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    TextButton(
                                        onClick = onDismiss,
                                        modifier = Modifier.height(50.dp)
                                    ) {
                                        Text("لاحقاً")
                                    }
                                    if (needsUnknownSourcesPermission) {
                                        Button(
                                            onClick = {
                                                installPermissionLauncher.launch(
                                                    AppUpdateService.buildInstallPermissionIntent(context)
                                                )
                                            },
                                            shape = RoundedCornerShape(16.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = emerald,
                                                contentColor = Color.White
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(50.dp)
                                                .testTag("grant_install_permission_button")
                                        ) {
                                            Icon(Icons.Filled.Security, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(8.dp))
                                            Text("السماح بالتثبيت", fontWeight = FontWeight.Bold)
                                        }
                                    } else {
                                        Button(
                                            onClick = { launchApkInstaller(state.apkFilePath) },
                                            shape = RoundedCornerShape(14.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = emerald,
                                                contentColor = Color.White
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("install_downloaded_apk_button")
                                        ) {
                                            Icon(Icons.Filled.InstallMobile, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("تثبيت التحديث الآن", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    is AppUpdateUiState.Error -> {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = state.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(14.dp)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            TextButton(
                                onClick = onDismiss,
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("إغلاق")
                            }
                            Button(
                                onClick = {
                                    val rel = state.release
                                    if (rel != null) onStartDownload(rel) else onCheckAgain()
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("إعادة المحاولة")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UpdateMetaPills(
    currentVersion: String,
    release: AppUpdateRelease,
    accentColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            color = accentColor.copy(alpha = 0.14f),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.30f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(Icons.Filled.NewReleases, contentDescription = null, tint = accentColor, modifier = Modifier.size(15.dp))
                Text(
                    text = "v$currentVersion ← v${release.versionName}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = accentColor
                )
            }
        }

        if (release.apkSizeBytes > 0L) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = AppUpdateService.formatBytesMb(release.apkSizeBytes),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }

        if (release.publishedDate.isNotBlank()) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = release.publishedDate,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun ChangelogNotesCard(
    title: String,
    notes: List<String>,
    accentColor: Color
) {
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.58f),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 210.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                notes.forEach { line ->
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 6.dp)
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(accentColor)
                        )
                        Text(
                            text = line,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}
