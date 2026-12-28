package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.security.AppLockManager
import com.example.ui.components.NovaCard
import com.example.ui.theme.LocalNovaGlass
import com.example.ui.theme.novaOutlinedTextFieldColors
import com.google.mlkit.common.sdkinternal.MlKitContext
import com.google.mlkit.vision.barcode.BarcodeScanner
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun createQrScannerSafely(appContext: Context): Result<BarcodeScanner> = runCatching {
    runCatching { MlKitContext.initializeIfNeeded(appContext) }
    val options = BarcodeScannerOptions.Builder()
        .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
        .build()
    BarcodeScanning.getClient(options)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QrScannerScreen(
    onScannedText: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val appContext = remember(context) { context.applicationContext }
    val lifecycleOwner = LocalLifecycleOwner.current
    val glass = LocalNovaGlass.current

    val isActiveLifecycle = remember {
        AtomicBoolean(
            lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        )
    }

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var permissionDeniedPermanently by remember { mutableStateOf(false) }
    var scannerError by remember { mutableStateOf<String?>(null) }
    var retryToken by remember { mutableIntStateOf(0) }
    var previewView by remember { mutableStateOf<PreviewView?>(null) }
    val scannedOnce = remember(retryToken) { AtomicBoolean(false) }
    val latestOnScannedText by androidx.compose.runtime.rememberUpdatedState(onScannedText)

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        if (!granted) {
            val activity = context.findActivity()
            permissionDeniedPermanently = activity != null &&
                !ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.CAMERA)
        } else {
            permissionDeniedPermanently = false
            scannerError = null
        }
    }

    // Track lifecycle active state and re-check camera permission when returning from App Settings
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    isActiveLifecycle.set(true)
                    val grantedNow = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                        PackageManager.PERMISSION_GRANTED
                    if (grantedNow != hasCameraPermission) {
                        hasCameraPermission = grantedNow
                        if (grantedNow) {
                            permissionDeniedPermanently = false
                            scannerError = null
                        }
                    }
                }
                Lifecycle.Event.ON_PAUSE,
                Lifecycle.Event.ON_STOP,
                Lifecycle.Event.ON_DESTROY -> {
                    isActiveLifecycle.set(false)
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            isActiveLifecycle.set(false)
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val showCameraPreview = hasCameraPermission && scannerError == null
    DisposableEffect(showCameraPreview) {
        onDispose {
            // Ensure unmounted PreviewView reference is never reused on Retry or re-entry
            previewView = null
        }
    }

    if (showCameraPreview) {
        val activePreview = previewView
        DisposableEffect(activePreview, lifecycleOwner, retryToken) {
            if (activePreview == null) {
                return@DisposableEffect onDispose {}
            }

            val disposed = AtomicBoolean(false)
            val scannerClosed = AtomicBoolean(false)
            val inFlightFrames = java.util.concurrent.atomic.AtomicInteger(0)
            val mainExecutor = ContextCompat.getMainExecutor(context)
            val cameraExecutor = Executors.newSingleThreadExecutor()

            val scannerResult = createQrScannerSafely(appContext)
            val scanner = scannerResult.getOrNull()
            if (scanner == null) {
                val err = scannerResult.exceptionOrNull()
                scannerError = err?.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "QR scanner engine could not be initialized on this device."
                cameraExecutor.shutdownNow()
                return@DisposableEffect onDispose {}
            }

            fun closeScannerIfIdle() {
                if (disposed.get() && inFlightFrames.get() == 0 && scannerClosed.compareAndSet(false, true)) {
                    runCatching { scanner.close() }
                }
            }

            var boundCameraProvider: ProcessCameraProvider? = null
            var boundAnalysis: ImageAnalysis? = null

            fun releaseCameraResources() {
                disposed.set(true)
                runCatching { boundAnalysis?.clearAnalyzer() }
                boundAnalysis = null
                runCatching { boundCameraProvider?.unbindAll() }
                boundCameraProvider = null
                runCatching { cameraExecutor.shutdownNow() }
                closeScannerIfIdle()
            }

            val cameraProviderFuture = runCatching { ProcessCameraProvider.getInstance(context) }
                .getOrElse { err ->
                    scannerError = err.localizedMessage ?: "Camera service is unavailable."
                    releaseCameraResources()
                    return@DisposableEffect onDispose {}
                }

            cameraProviderFuture.addListener({
                if (disposed.get() || lifecycleOwner.lifecycle.currentState == Lifecycle.State.DESTROYED) {
                    releaseCameraResources()
                    return@addListener
                }
                try {
                    val provider = cameraProviderFuture.get()
                    if (disposed.get()) {
                        runCatching { provider.unbindAll() }
                        releaseCameraResources()
                        return@addListener
                    }
                    boundCameraProvider = provider

                    val selector = when {
                        provider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) -> CameraSelector.DEFAULT_BACK_CAMERA
                        provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA) -> CameraSelector.DEFAULT_FRONT_CAMERA
                        else -> {
                            scannerError = "No camera hardware is available on this device."
                            releaseCameraResources()
                            return@addListener
                        }
                    }

                    val preview = Preview.Builder().build().also {
                        it.surfaceProvider = activePreview.surfaceProvider
                    }
                    val analysis = ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()
                    boundAnalysis = analysis

                    analysis.setAnalyzer(cameraExecutor) @androidx.annotation.OptIn(androidx.camera.core.ExperimentalGetImage::class) { imageProxy ->
                        if (disposed.get() || !isActiveLifecycle.get() || scannedOnce.get()) {
                            imageProxy.close()
                            return@setAnalyzer
                        }
                        val mediaImage = imageProxy.image
                        if (mediaImage == null) {
                            imageProxy.close()
                            return@setAnalyzer
                        }
                        val inputImage = try {
                            InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
                        } catch (_: Throwable) {
                            imageProxy.close()
                            return@setAnalyzer
                        }

                        inFlightFrames.incrementAndGet()
                        if (disposed.get() || !isActiveLifecycle.get()) {
                            imageProxy.close()
                            if (inFlightFrames.decrementAndGet() == 0) {
                                closeScannerIfIdle()
                            }
                            return@setAnalyzer
                        }

                        try {
                            scanner.process(inputImage)
                                .addOnSuccessListener { barcodes ->
                                    if (disposed.get() || !isActiveLifecycle.get()) return@addOnSuccessListener
                                    val raw = barcodes.firstOrNull { !it.rawValue.isNullOrBlank() }?.rawValue
                                    if (!raw.isNullOrBlank() && scannedOnce.compareAndSet(false, true)) {
                                        mainExecutor.execute {
                                            if (!disposed.get() && isActiveLifecycle.get()) {
                                                latestOnScannedText(raw)
                                            }
                                        }
                                    }
                                }
                                .addOnCompleteListener {
                                    imageProxy.close()
                                    if (inFlightFrames.decrementAndGet() == 0) {
                                        closeScannerIfIdle()
                                    }
                                }
                        } catch (_: Throwable) {
                            imageProxy.close()
                            if (inFlightFrames.decrementAndGet() == 0) {
                                closeScannerIfIdle()
                            }
                        }
                    }

                    provider.unbindAll()
                    provider.bindToLifecycle(
                        lifecycleOwner,
                        selector,
                        preview,
                        analysis
                    )
                } catch (t: Throwable) {
                    val wasDisposed = disposed.get()
                    releaseCameraResources()
                    if (!wasDisposed) {
                        scannerError = t.localizedMessage?.takeIf { it.isNotBlank() }
                            ?: "Unable to start camera preview."
                    }
                }
            }, mainExecutor)

            onDispose {
                releaseCameraResources()
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.9f),
                        tonalElevation = 3.dp
                    ) {
                        Text(
                            text = if (scannerError != null) "Scanner Error" else "Point camera at a QR code",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                },
                navigationIcon = {
                    FilledTonalIconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .padding(start = 8.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("qr_back_button"),
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f),
                            contentColor = MaterialTheme.colorScheme.onSurface
                        )
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = androidx.compose.ui.graphics.Color.Transparent,
                    scrolledContainerColor = androidx.compose.ui.graphics.Color.Transparent
                )
            )
        }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize()) {
            when {
                !hasCameraPermission -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .displayCutoutPadding()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        NovaCard(
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier.widthIn(max = 460.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    Icons.Outlined.QrCodeScanner,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(48.dp)
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    "Camera Permission Needed",
                                    style = MaterialTheme.typography.titleLarge,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = if (permissionDeniedPermanently) {
                                        "Camera access was denied. Enable Camera permission in Android App Settings to scan QR codes."
                                    } else {
                                        "Grant camera permission to scan website QR codes."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                if (permissionDeniedPermanently) {
                                    Button(
                                        onClick = {
                                            val intent = Intent(
                                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                                Uri.fromParts("package", context.packageName, null)
                                            )
                                            runCatching { context.startActivity(intent) }
                                        },
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .minimumInteractiveComponentSize()
                                            .testTag("qr_open_settings_button")
                                    ) {
                                        Text("Open App Settings")
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                }
                                OutlinedButton(
                                    onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .minimumInteractiveComponentSize()
                                        .testTag("qr_allow_camera_button")
                                ) {
                                    Text("Allow Camera")
                                }
                            }
                        }
                    }
                }

                scannerError != null -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .displayCutoutPadding()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        NovaCard(
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier
                                .widthIn(max = 460.dp)
                                .testTag("qr_scanner_error_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    Icons.Outlined.ErrorOutline,
                                    contentDescription = null,
                                    tint = glass.errorColor,
                                    modifier = Modifier.size(48.dp)
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    "QR Scanner Unavailable",
                                    style = MaterialTheme.typography.titleLarge,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = scannerError.orEmpty(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    TextButton(
                                        onClick = onBack,
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Text("Go Back")
                                    }
                                    Button(
                                        onClick = {
                                            previewView = null
                                            scannerError = null
                                            retryToken++
                                        },
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .minimumInteractiveComponentSize()
                                            .testTag("qr_retry_button")
                                    ) {
                                        Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Retry")
                                    }
                                }
                            }
                        }
                    }
                }

                else -> {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            PreviewView(ctx).also { created ->
                                previewView = created
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun AppLockScreen(
    storedPinHash: String,
    onUnlocked: () -> Unit,
    onUpgradePinHash: ((String) -> Unit)? = null
) {
    val context = LocalContext.current
    val glass = LocalNovaGlass.current
    val scope = rememberCoroutineScope()
    val activity = context.findActivity() as? FragmentActivity
    val biometricsSupported = remember(context) { AppLockManager.canUseBiometrics(context) }

    var pinInput by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var isVerifying by remember { mutableStateOf(false) }

    val triggerBiometric: () -> Unit = {
        if (activity != null && biometricsSupported) {
            AppLockManager.authenticateBiometric(
                activity = activity,
                onSuccess = onUnlocked,
                onFallbackToPin = { errorMsg = null },
                onError = { msg -> errorMsg = msg }
            )
        }
    }

    LaunchedEffect(Unit) {
        if (biometricsSupported) {
            triggerBiometric()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        NovaCard(
            shape = RoundedCornerShape(28.dp),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 440.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(76.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Outlined.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(stringResource(R.string.lock_title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    stringResource(R.string.lock_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(18.dp))

                OutlinedTextField(
                    value = pinInput,
                    onValueChange = {
                        if (it.length <= 6 && it.all { c -> c.isDigit() }) {
                            pinInput = it
                            errorMsg = null
                        }
                    },
                    label = { Text(stringResource(R.string.lock_enter_pin)) },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    shape = MaterialTheme.shapes.large,
                    colors = novaOutlinedTextFieldColors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("applock_pin_input")
                )

                errorMsg?.let {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(it, color = glass.errorColor, style = MaterialTheme.typography.bodySmall)
                }

                Spacer(modifier = Modifier.height(14.dp))
                val incorrectPinText = stringResource(R.string.lock_incorrect_pin)
                Button(
                    enabled = !isVerifying,
                    onClick = {
                        val remainingMs = AppLockManager.pinAttemptLimiter.remainingLockoutMs()
                        if (remainingMs > 0L) {
                            val seconds = ((remainingMs + 999L) / 1000L).coerceAtLeast(1L)
                            errorMsg = context.getString(R.string.lock_rate_limited, seconds)
                            return@Button
                        }
                        val candidate = pinInput
                        isVerifying = true
                        scope.launch {
                            val ok = AppLockManager.verifyPinAsync(candidate, storedPinHash)
                            isVerifying = false
                            if (ok) {
                                AppLockManager.pinAttemptLimiter.recordSuccess()
                                if (AppLockManager.needsRehash(storedPinHash)) {
                                    onUpgradePinHash?.invoke(candidate)
                                }
                                onUnlocked()
                            } else {
                                val lockoutMs = AppLockManager.pinAttemptLimiter.recordFailure()
                                errorMsg = if (lockoutMs > 0L) {
                                    val seconds = ((lockoutMs + 999L) / 1000L).coerceAtLeast(1L)
                                    context.getString(R.string.lock_rate_limited, seconds)
                                } else {
                                    incorrectPinText
                                }
                            }
                        }
                    },
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("applock_unlock_button")
                ) {
                    Text(if (isVerifying) stringResource(R.string.lock_verifying) else stringResource(R.string.lock_unlock_pin))
                }

                if (biometricsSupported) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = triggerBiometric,
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                    ) {
                        Icon(Icons.Outlined.Fingerprint, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.lock_use_biometrics))
                    }
                }
            }
        }
    }
}
