package com.dhakamart.sareeapp.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import com.dhakamart.sareeapp.ui.components.*
import com.dhakamart.sareeapp.ui.theme.*
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import kotlinx.coroutines.delay

/** Screen 1: Splash */
@Composable
fun SplashScreen(onFinished: () -> Unit) {
    var progress by remember { mutableFloatStateOf(0.15f) }
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(durationMillis = 1700),
        label = "splashBar"
    )

    LaunchedEffect(Unit) {
        progress = 1f
        delay(2000)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DhakaTokens.BgSurface)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .neuLarge(24.dp)
                    .padding(horizontal = 28.dp, vertical = 22.dp),
                contentAlignment = Alignment.Center
            ) {
                AssetOrUrlImage(
                    model = "file:///android_asset/brand/logo.png",
                    contentDescription = "Dhaka Mart",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.width(220.dp).height(44.dp)
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "Luxury Fashion & Lifestyle",
                style = DhakaTokens.Heading1.copy(fontSize = 18.sp),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(28.dp))

            Box(
                modifier = Modifier
                    .width(180.dp)
                    .height(6.dp)
                    .neuPressed(3.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(animatedProgress)
                        .clip(RoundedCornerShape(3.dp))
                        .background(DhakaTokens.AccentGold)
                )
            }
        }
    }
}

/** Screens 2, 3, 4: Onboarding 1..3 */
@Composable
fun OnboardingScreen(
    step: Int, // 1, 2, or 3
    onNext: () -> Unit,
    onSkip: () -> Unit
) {
    val title = when (step) {
        1 -> "Sarees for every occasion"
        2 -> "Order online, pay your way"
        else -> "Visit our outlets"
    }
    val subtitle = when (step) {
        1 -> "Handpicked Kanchipuram, Katan, Jamdani, Bridal & Party Sarees from Dhaka Mart."
        2 -> "Order online with flexible delivery and live order tracking — guest checkout ready."
        else -> "Experience our collections in person at Dhanmondi, Mirpur 1 & Uttara."
    }
    val imagePath = when (step) {
        1 -> "file:///android_asset/brand/section-kanchipuram-2.jpg"
        2 -> "file:///android_asset/brand/section-bridal-heritage-2.jpg"
        else -> "file:///android_asset/brand/section-ethnic-haven-2.jpg"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DhakaTokens.BgSurface)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            NeuGhostButton(text = "Skip", onClick = onSkip)
        }

        Spacer(modifier = Modifier.height(12.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .neuLarge(24.dp)
                .padding(12.dp)
        ) {
            AssetOrUrlImage(
                model = imagePath,
                contentDescription = title,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(18.dp))
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = title,
            style = DhakaTokens.DisplayHero,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = subtitle,
            style = DhakaTokens.Body.copy(color = DhakaTokens.TextMuted),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp)
        )

        if (step == 2) {
            Spacer(modifier = Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .neuSmall(16.dp)
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                AssetOrUrlImage(
                    model = "file:///android_asset/brand/payment-logos.png",
                    contentDescription = "bKash, Nagad, Cards",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.height(26.dp).fillMaxWidth(0.75f)
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            for (dot in 1..3) {
                Box(
                    modifier = Modifier
                        .size(width = if (dot == step) 24.dp else 10.dp, height = 10.dp)
                        .clip(CircleShape)
                        .background(if (dot == step) DhakaTokens.AccentRed else DhakaTokens.ShadowDark)
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        NeuPrimaryButton(
            text = if (step == 3) "Start Shopping" else "Next",
            onClick = onNext,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))
    }
}

/** Screen 5: Login */
@Composable
fun LoginScreen(
    onLoginSuccess: (name: String, phone: String) -> Unit,
    onGoogleIdToken: (idToken: String, onDone: (Boolean, String?) -> Unit) -> Unit,
    onContinueWithOtp: (phone: String) -> Unit,
    onGoRegister: () -> Unit,
    onGoForgot: () -> Unit,
    onContinueGuest: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var phone by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPwd by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    val googleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            runCatching {
                val account = GoogleSignIn.getSignedInAccountFromIntent(result.data)
                    .getResult(ApiException::class.java)
                val token = account.idToken
                if (!token.isNullOrBlank()) {
                    onGoogleIdToken(token) { ok, err ->
                        if (!ok) error = err ?: "Google Sign-In failed."
                    }
                } else {
                    error = "Google Sign-In did not return an ID token. Check Firebase SHA-1 fingerprint."
                }
            }.onFailure { e ->
                error = "Google Sign-In failed: ${e.message ?: "cancelled"}"
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DhakaTokens.BgSurface)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        NeuTopBar(title = "Sign In", showBack = true, onBack = onBack)

        Spacer(modifier = Modifier.height(16.dp))

        Text("Welcome back", style = DhakaTokens.DisplayHero)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            "Sign in with your phone number to pre-fill delivery addresses and view past orders.",
            style = DhakaTokens.Body.copy(color = DhakaTokens.TextMuted)
        )

        Spacer(modifier = Modifier.height(24.dp))

        NeuTextField(
            value = phone,
            onValueChange = { phone = it; error = null },
            placeholder = "Phone number (e.g. 017XXXXXXXX)",
            leadingIcon = Icons.Outlined.Phone,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
        )

        Spacer(modifier = Modifier.height(14.dp))

        NeuTextField(
            value = password,
            onValueChange = { password = it; error = null },
            placeholder = "Password",
            leadingIcon = Icons.Outlined.Lock,
            visualTransformation = if (showPwd) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                Icon(
                    imageVector = if (showPwd) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                    contentDescription = "Toggle password",
                    tint = DhakaTokens.TextMuted,
                    modifier = Modifier.clickable { showPwd = !showPwd }
                )
            }
        )

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            NeuGhostButton(text = "Forgot password?", onClick = onGoForgot)
        }

        if (error != null) {
            Text(error!!, color = DhakaTokens.AlertRed, fontSize = 13.sp, modifier = Modifier.padding(vertical = 6.dp))
        }

        Spacer(modifier = Modifier.height(8.dp))

        NeuPrimaryButton(
            text = "Sign In",
            onClick = {
                if (phone.filter { it.isDigit() }.length < 11 || password.length < 4) {
                    error = "Enter a valid phone number and password (min 4 chars)."
                } else {
                    onLoginSuccess("Dhaka Mart Member", phone)
                }
            },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))

        NeuSecondaryButton(
            text = "Continue with OTP",
            onClick = {
                if (phone.filter { it.isDigit() }.length < 11) {
                    error = "Enter your 11-digit phone number first."
                } else {
                    onContinueWithOtp(phone)
                }
            },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(16.dp))
        GoldAccentRule()
        Spacer(modifier = Modifier.height(16.dp))

        Spacer(modifier = Modifier.height(12.dp))

        NeuPrimaryButton(
            text = "Continue with Google",
            onClick = {
                val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
                val webClientId = if (resId != 0) context.getString(resId) else ""
                if (webClientId.isBlank()) {
                    error = "Configure Firebase (google-services.json) to enable Google Sign-In."
                } else {
                    val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                        .requestIdToken(webClientId)
                        .requestEmail()
                        .build()
                    googleLauncher.launch(GoogleSignIn.getClient(context, gso).signInIntent)
                }
            },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))

        NeuSecondaryButton(
            text = "Continue as Guest",
            onClick = onContinueGuest,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("New to Dhaka Mart?", style = DhakaTokens.Body)
            NeuGhostButton(text = "Create account", onClick = onGoRegister)
        }
    }
}

/** Screen 6: Register */
@Composable
fun RegisterScreen(
    onRegisterSuccess: (name: String, phone: String) -> Unit,
    onBack: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DhakaTokens.BgSurface)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        NeuTopBar(title = "Create Account", showBack = true, onBack = onBack)

        Spacer(modifier = Modifier.height(16.dp))
        Text("Join Dhaka Mart", style = DhakaTokens.DisplayHero)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            "Save your delivery addresses, wishlist, and re-order sarees in two taps.",
            style = DhakaTokens.Body.copy(color = DhakaTokens.TextMuted)
        )

        Spacer(modifier = Modifier.height(24.dp))

        NeuTextField(
            value = name,
            onValueChange = { name = it; error = null },
            placeholder = "Full name",
            leadingIcon = Icons.Outlined.Person
        )

        Spacer(modifier = Modifier.height(14.dp))

        NeuTextField(
            value = phone,
            onValueChange = { phone = it; error = null },
            placeholder = "Phone number (017XXXXXXXX)",
            leadingIcon = Icons.Outlined.Phone,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
        )

        Spacer(modifier = Modifier.height(14.dp))

        NeuTextField(
            value = password,
            onValueChange = { password = it; error = null },
            placeholder = "Password (min 4 characters)",
            leadingIcon = Icons.Outlined.Lock,
            visualTransformation = PasswordVisualTransformation()
        )

        if (error != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(error!!, color = DhakaTokens.AlertRed, fontSize = 13.sp)
        }

        Spacer(modifier = Modifier.height(24.dp))

        NeuPrimaryButton(
            text = "Create Account",
            onClick = {
                if (name.trim().length < 2 || phone.filter { it.isDigit() }.length < 11 || password.length < 4) {
                    error = "Please enter your name, 11-digit phone number, and password."
                } else {
                    onRegisterSuccess(name.trim(), phone.trim())
                }
            },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/** Screen 7: OTP Verification */
@Composable
fun OtpVerificationScreen(
    phone: String,
    title: String = "Verify OTP",
    onVerified: () -> Unit,
    onBack: () -> Unit
) {
    var otp by remember { mutableStateOf("") }
    var secondsLeft by remember { mutableIntStateOf(45) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(secondsLeft) {
        if (secondsLeft > 0) {
            delay(1000)
            secondsLeft -= 1
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DhakaTokens.BgSurface)
            .padding(16.dp)
    ) {
        NeuTopBar(title = title, showBack = true, onBack = onBack)

        Spacer(modifier = Modifier.height(20.dp))
        Text("Enter 6-digit code", style = DhakaTokens.DisplayHero)
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            "We sent an SMS verification code to $phone.",
            style = DhakaTokens.Body.copy(color = DhakaTokens.TextMuted)
        )

        Spacer(modifier = Modifier.height(24.dp))

        NeuTextField(
            value = otp,
            onValueChange = { if (it.length <= 6 && it.all { c -> c.isDigit() }) otp = it; error = null },
            placeholder = "6-digit SMS code",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
        )

        if (error != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(error!!, color = DhakaTokens.AlertRed, fontSize = 13.sp)
        }

        Spacer(modifier = Modifier.height(20.dp))

        NeuPrimaryButton(
            text = "Verify & Continue",
            onClick = {
                if (otp.length != 6) {
                    error = "Please enter all 6 digits."
                } else {
                    onVerified()
                }
            },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(14.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            if (secondsLeft > 0) {
                Text("Resend code in ${secondsLeft}s", style = DhakaTokens.Caption)
            } else {
                NeuGhostButton(text = "Resend SMS code", onClick = { secondsLeft = 45 })
            }
        }
    }
}

/** Screen 8: Forgot Password */
@Composable
fun ForgotPasswordScreen(
    onSendOtp: (phone: String) -> Unit,
    onBack: () -> Unit
) {
    var phone by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DhakaTokens.BgSurface)
            .padding(16.dp)
    ) {
        NeuTopBar(title = "Reset Password", showBack = true, onBack = onBack)

        Spacer(modifier = Modifier.height(20.dp))
        Text("Forgot password?", style = DhakaTokens.DisplayHero)
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            "Enter your registered phone number and we will send a 6-digit OTP.",
            style = DhakaTokens.Body.copy(color = DhakaTokens.TextMuted)
        )

        Spacer(modifier = Modifier.height(24.dp))

        NeuTextField(
            value = phone,
            onValueChange = { phone = it; error = null },
            placeholder = "Phone number (017XXXXXXXX)",
            leadingIcon = Icons.Outlined.Phone,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
        )

        if (error != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(error!!, color = DhakaTokens.AlertRed, fontSize = 13.sp)
        }

        Spacer(modifier = Modifier.height(20.dp))

        NeuPrimaryButton(
            text = "Send OTP",
            onClick = {
                if (phone.filter { it.isDigit() }.length < 11) {
                    error = "Enter a valid 11-digit Bangladesh phone number."
                } else {
                    onSendOtp(phone)
                }
            },
            modifier = Modifier.fillMaxWidth()
        )
    }
}
