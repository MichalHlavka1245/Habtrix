package com.example.habtrix.UI

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import com.example.habtrix.Network.ApiClient
import com.example.habtrix.Network.GoogleSignInCancelled
import com.example.habtrix.Network.GoogleSignInHelper
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.habtrix.Data.Models.UserAuthIntent
import com.example.habtrix.Data.Models.UserModel
import com.example.habtrix.R
import com.example.habtrix.resources.Res
import com.example.habtrix.resources.back
import org.jetbrains.compose.resources.painterResource

enum class AuthStep {
    WELCOME_CREATE,
    REGISTRATION_FORM,
    REGISTRATION_SUCCESS,
    WELCOME_LOGIN,
    LOGIN_FORM
}

@Composable
fun LoginScreen(
    onAuthSuccess: () -> Unit = {},
    onBackClick: () -> Unit = {},
    context: Context = LocalContext.current,
    userModel: UserModel = remember(context) { UserModel(context) }
) {
    val authState by userModel.state.collectAsState()

    var currentStep by remember { mutableStateOf(AuthStep.WELCOME_CREATE) }

    // Form inputs
    var username by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var repeatPassword by remember { mutableStateOf("") }
    var staySigned by remember { mutableStateOf(true) }

    var isPasswordVisible by remember { mutableStateOf(false) }
    var isRepeatPasswordVisible by remember { mutableStateOf(false) }
    var localErrorMessage by remember { mutableStateOf<String?>(null) }

    // Skutočné Google prihlásenie: výber účtu -> Firebase Auth -> Firebase ID token -> backend.
    val scope = rememberCoroutineScope()
    val startGoogleSignIn: () -> Unit = {
        userModel.processIntent(UserAuthIntent.GoogleStarted)
        scope.launch {
            try {
                val firebaseIdToken = GoogleSignInHelper.signInForFirebaseIdToken(context)
                userModel.processIntent(UserAuthIntent.GoogleAuth(firebaseIdToken))
            } catch (e: CancellationException) {
                throw e
            } catch (e: GoogleSignInCancelled) {
                userModel.processIntent(UserAuthIntent.GoogleFailed(null))
            } catch (e: Exception) {
                userModel.processIntent(UserAuthIntent.GoogleFailed(e.message ?: "Google prihlásenie zlyhalo"))
            }
        }
    }

    // Auto-advance on successful login. Volá sa v LaunchedEffect, nie priamo počas
    // composition – zápis stavu rodiča počas composition Compose neprekreslí spoľahlivo
    // (appka potom po reštarte zostala visieť na registračnej obrazovke).
    LaunchedEffect(authState.isLoggedIn) {
        if (authState.isLoggedIn) onAuthSuccess()
    }

    // Registration screen is shown only after the backend really created the user in Firestore.
    LaunchedEffect(authState.registrationCompleted) {
        if (authState.registrationCompleted) {
            currentStep = AuthStep.REGISTRATION_SUCCESS
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(white)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // STEP 1: WELCOME CREATE ACCOUNT GATE (Top-Left in mockup)
            if (currentStep == AuthStep.WELCOME_CREATE) {
                Spacer(modifier = Modifier.height(40.dp))

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(R.string.auth_create_account_title),
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = black,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = stringResource(R.string.auth_create_account_subtitle),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Normal,
                        color = black,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(40.dp))

                    // Black Register Button
                    Button(
                        onClick = { currentStep = AuthStep.REGISTRATION_FORM },
                        colors = ButtonDefaults.buttonColors(containerColor = black, contentColor = white),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.auth_register_button),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = white
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Text(
                        text = stringResource(R.string.auth_or_divider),
                        fontSize = 16.sp,
                        color = gray_text
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    // Google Auth Button
                    Button(
                        onClick = startGoogleSignIn,
                        enabled = !authState.isLoading,
                        colors = ButtonDefaults.buttonColors(containerColor = white, contentColor = black),
                        border = BorderStroke(1.dp, gray_bg),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.auth_google_continue),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = black
                        )
                    }

                    GoogleErrorText(authState.errorMessage)

                    Spacer(modifier = Modifier.height(30.dp))

                    Text(
                        text = stringResource(R.string.auth_google_drive_info),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = black,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                TextButton(onClick = { currentStep = AuthStep.WELCOME_LOGIN }) {
                    Text(
                        text = "Už máte účet? Prihlásiť sa",
                        fontSize = 16.sp,
                        color = black,
                        textDecoration = TextDecoration.Underline
                    )
                }
            }

            // STEP 2: REGISTRATION FORM (Top-Middle in mockup)
            else if (currentStep == AuthStep.REGISTRATION_FORM) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { currentStep = AuthStep.WELCOME_CREATE }) {
                            Icon(
                                painter = painterResource(Res.drawable.back),
                                contentDescription = "Back",
                                tint = black,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Text(
                            text = "Registration",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = black,
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.size(40.dp))
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Text("User name", fontSize = 14.sp, color = black)
                    Spacer(modifier = Modifier.height(6.dp))
                    AuthTextField(
                        value = username,
                        onValueChange = { username = it },
                        placeholder = "Jožko Mrkvička"
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Text("Email", fontSize = 14.sp, color = black)
                    Spacer(modifier = Modifier.height(6.dp))
                    AuthTextField(
                        value = email,
                        onValueChange = { email = it },
                        placeholder = "jozko@mrkvicka.com"
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Text("Password", fontSize = 14.sp, color = black)
                    Spacer(modifier = Modifier.height(6.dp))
                    AuthTextField(
                        value = password,
                        onValueChange = { password = it },
                        isPassword = true,
                        isPasswordVisible = isPasswordVisible,
                        onTogglePassword = { isPasswordVisible = !isPasswordVisible }
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Text("Repeat password", fontSize = 14.sp, color = black)
                    Spacer(modifier = Modifier.height(6.dp))
                    AuthTextField(
                        value = repeatPassword,
                        onValueChange = { repeatPassword = it },
                        isPassword = true,
                        isPasswordVisible = isRepeatPasswordVisible,
                        onTogglePassword = { isRepeatPasswordVisible = !isRepeatPasswordVisible }
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text("8 characters minimum\na number\none symbol minimum", fontSize = 13.sp, color = gray_text)

                    val displayRegError = localErrorMessage ?: authState.errorMessage
                    if (displayRegError != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = displayRegError,
                            fontSize = 13.sp,
                            color = red,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (authState.notice != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = authState.notice!!,
                            fontSize = 13.sp,
                            color = green,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    Button(
                        onClick = {
                            if (password != repeatPassword) {
                                localErrorMessage = "Heslá sa nezhodujú!"
                            } else if (email.isBlank() || !email.contains("@")) {
                                localErrorMessage = "Zadajte platnú e-mailovú adresu!"
                            } else if (password.length < 6) {
                                localErrorMessage = "Heslo musí mať aspoň 6 znakov!"
                            } else {
                                localErrorMessage = null
                                userModel.processIntent(
                                    UserAuthIntent.Register(
                                        email = email.trim(),
                                        pass = password,
                                        fullName = username.ifBlank { "Jožko Mrkvička" }
                                    )
                                )
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = black, contentColor = white),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                    ) {
                        Text("Register", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = white)
                    }
                }
            }

            // STEP 3: REGISTRATION SUCCESS SCREEN (Top-Right in mockup)
            else if (currentStep == AuthStep.REGISTRATION_SUCCESS) {
                Spacer(modifier = Modifier.height(60.dp))

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(R.string.auth_success_title),
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = black,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "Only one click to explore online education.",
                        fontSize = 16.sp,
                        color = gray_text,
                        textAlign = TextAlign.Center
                    )

                    if (authState.notice != null) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = authState.notice!!,
                            fontSize = 13.sp,
                            color = green,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                    }

                    Spacer(modifier = Modifier.height(40.dp))

                    Button(
                        onClick = { currentStep = AuthStep.LOGIN_FORM },
                        colors = ButtonDefaults.buttonColors(containerColor = black, contentColor = white),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                    ) {
                        Text("Log in", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = white)
                    }
                }

                Spacer(modifier = Modifier.height(40.dp))
            }

            // STEP 4: WELCOME LOGIN GATE (Bottom-Left in mockup)
            else if (currentStep == AuthStep.WELCOME_LOGIN) {
                Spacer(modifier = Modifier.height(60.dp))

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(R.string.auth_login_gate_title),
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = black,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(40.dp))

                    Button(
                        onClick = { currentStep = AuthStep.LOGIN_FORM },
                        colors = ButtonDefaults.buttonColors(containerColor = black, contentColor = white),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                    ) {
                        Text("Login", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = white)
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Text("or", fontSize = 16.sp, color = gray_text)

                    Spacer(modifier = Modifier.height(20.dp))

                    Button(
                        onClick = startGoogleSignIn,
                        enabled = !authState.isLoading,
                        colors = ButtonDefaults.buttonColors(containerColor = white, contentColor = black),
                        border = BorderStroke(1.dp, gray_bg),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                    ) {
                        Text("Continue with Google", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = black)
                    }

                    GoogleErrorText(authState.errorMessage)
                }

                Spacer(modifier = Modifier.height(20.dp))

                TextButton(onClick = { currentStep = AuthStep.WELCOME_CREATE }) {
                    Text(
                        text = "Nemáte účet? Registrovať sa",
                        fontSize = 16.sp,
                        color = black,
                        textDecoration = TextDecoration.Underline
                    )
                }
            }

            // STEP 5: LOGIN FORM (Bottom-Middle & Right in mockup)
            else if (currentStep == AuthStep.LOGIN_FORM) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { currentStep = AuthStep.WELCOME_LOGIN }) {
                            Icon(
                                painter = painterResource(Res.drawable.back),
                                contentDescription = "Back",
                                tint = black,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Text(
                            text = "Log into account",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = black,
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.size(40.dp))
                    }

                    Spacer(modifier = Modifier.height(30.dp))

                    Text("Email", fontSize = 14.sp, color = black)
                    Spacer(modifier = Modifier.height(6.dp))
                    AuthTextField(
                        value = email,
                        onValueChange = { email = it },
                        placeholder = "jozko@mrkvicka.com"
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    Text("Password", fontSize = 14.sp, color = black)
                    Spacer(modifier = Modifier.height(6.dp))
                    AuthTextField(
                        value = password,
                        onValueChange = { password = it },
                        isPassword = true,
                        isPasswordVisible = isPasswordVisible,
                        onTogglePassword = { isPasswordVisible = !isPasswordVisible }
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = staySigned,
                            onCheckedChange = { staySigned = it },
                            colors = CheckboxDefaults.colors(checkedColor = black, checkmarkColor = white)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Stay signed", fontSize = 14.sp, color = black)
                    }

                    // Error message if any
                    val displayError = localErrorMessage ?: authState.errorMessage
                    if (displayError != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = displayError,
                            fontSize = 13.sp,
                            color = red,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (authState.notice != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = authState.notice!!,
                            fontSize = 13.sp,
                            color = green,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "API: ${ApiClient.baseUrl}",
                        fontSize = 11.sp,
                        color = gray_text
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    Button(
                        onClick = {
                            if (email.isNotBlank() && password.isNotBlank()) {
                                localErrorMessage = null
                                userModel.processIntent(
                                    UserAuthIntent.Login(
                                        email = email.trim(),
                                        pass = password
                                    )
                                )
                            }
                        },
                        enabled = !authState.isLoading,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (authState.isLoading) gray else black,
                            contentColor = white
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                    ) {
                        Text(
                            text = if (authState.isLoading) "Logging in..." else "Log in",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = white
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        TextButton(onClick = {
                            Toast.makeText(context, "Odkaz na obnovenie hesla bol odoslaný", Toast.LENGTH_SHORT).show()
                        }) {
                            Text(
                                text = "Forgot password?",
                                fontSize = 14.sp,
                                color = black,
                                textDecoration = TextDecoration.Underline
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String = "••••••••",
    isPassword: Boolean = false,
    isPasswordVisible: Boolean = false,
    onTogglePassword: (() -> Unit)? = null
) {
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        visualTransformation = if (isPassword && !isPasswordVisible) PasswordVisualTransformation() else VisualTransformation.None,
        textStyle = TextStyle(fontSize = 16.sp, color = black),
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .border(1.dp, gray_bg, RoundedCornerShape(12.dp)),
        decorationBox = { innerTextField ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    if (value.isEmpty()) {
                        Text(placeholder, fontSize = 16.sp, color = gray_text)
                    }
                    innerTextField()
                }

                if (isPassword && onTogglePassword != null) {
                    Text(
                        text = if (isPasswordVisible) "👁" else "👁‍🗨",
                        fontSize = 18.sp,
                        modifier = Modifier
                            .clickable { onTogglePassword() }
                            .padding(4.dp)
                    )
                }
            }
        }
    )
}

@Composable
private fun GoogleErrorText(message: String?) {
    if (message == null) return
    Spacer(modifier = Modifier.height(10.dp))
    Text(
        text = message,
        fontSize = 13.sp,
        color = red,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center
    )
}
