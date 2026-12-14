package com.example.habtrix.UI

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.habtrix.Data.Database.HabtrixDatabaseHelper
import com.example.habtrix.Data.Database.LocalUser
import com.example.habtrix.Network.ApiClient
import com.example.habtrix.Network.AuthResult
import com.example.habtrix.R
import com.example.habtrix.resources.Res
import com.example.habtrix.resources.back
import org.jetbrains.compose.resources.painterResource

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit = {},
    onBackClick: () -> Unit = {}
) {
    val context = LocalContext.current
    val dbHelper = remember(context) { HabtrixDatabaseHelper(context.applicationContext) }
    var isRegisterTab by remember { mutableStateOf(false) }

    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var fullName by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ThemeManager.screenBgColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isRegisterTab) "Registrácia" else "Prihlásenie",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = ThemeManager.textColor
                )

                IconButton(onClick = onBackClick) {
                    Icon(
                        painter = painterResource(Res.drawable.back),
                        contentDescription = "Späť",
                        tint = ThemeManager.iconColor,
                        modifier = Modifier.size(36.dp)
                    )
                }
            }

            // Tab Selector: Prihlásenie | Registrácia
            TabRow(
                selectedTabIndex = if (isRegisterTab) 1 else 0,
                containerColor = ThemeManager.screenBgColor,
                contentColor = ThemeManager.textColor,
                modifier = Modifier.fillMaxWidth()
            ) {
                Tab(
                    selected = !isRegisterTab,
                    onClick = { isRegisterTab = false },
                    text = { Text("Prihlásenie", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = ThemeManager.textColor) }
                )
                Tab(
                    selected = isRegisterTab,
                    onClick = { isRegisterTab = true },
                    text = { Text("Registrácia", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = ThemeManager.textColor) }
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = white,
                border = BorderStroke(ThemeManager.outerCardBorderWidth, ThemeManager.outerCardBorderColor),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (isRegisterTab) {
                        Text("Celé meno", fontSize = 14.sp, color = gray_text, modifier = Modifier.fillMaxWidth())
                        Spacer(modifier = Modifier.height(4.dp))
                        BasicTextField(
                            value = fullName,
                            onValueChange = { fullName = it },
                            singleLine = true,
                            textStyle = TextStyle(fontSize = 16.sp, color = black),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .border(1.dp, black, RoundedCornerShape(10.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                    }

                    Text("E-mailová adresa", fontSize = 14.sp, color = gray_text, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(4.dp))
                    BasicTextField(
                        value = email,
                        onValueChange = { email = it },
                        singleLine = true,
                        textStyle = TextStyle(fontSize = 16.sp, color = black),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .border(1.dp, black, RoundedCornerShape(10.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Text("Heslo", fontSize = 14.sp, color = gray_text, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(4.dp))
                    BasicTextField(
                        value = password,
                        onValueChange = { password = it },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        textStyle = TextStyle(fontSize = 16.sp, color = black),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .border(1.dp, black, RoundedCornerShape(10.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    Button(
                        onClick = {
                            if (email.isNotBlank() && password.isNotBlank()) {
                                isLoading = true
                                if (isRegisterTab) {
                                    ApiClient.register(
                                        email = email.trim(),
                                        pass = password,
                                        fullName = fullName.ifBlank { "Habtrix Užívateľ" },
                                        onSuccess = { result ->
                                            ApiClient.saveAuthToken(context, result.token)
                                            dbHelper.saveUser(
                                                LocalUser(
                                                    id = result.userId,
                                                    email = result.email,
                                                    fullName = result.fullName,
                                                    totalElo = result.totalElo,
                                                    currentRank = result.currentRank,
                                                    passwordHash = HabtrixDatabaseHelper.hashPassword(email, password)
                                                )
                                            )
                                            isLoading = false
                                            Toast.makeText(context, "Registrácia úspešná!", Toast.LENGTH_SHORT).show()
                                            onAuthSuccess()
                                        },
                                        onError = { msg ->
                                            isLoading = false
                                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                        }
                                    )
                                } else {
                                    ApiClient.login(
                                        email = email.trim(),
                                        pass = password,
                                        onSuccess = { result ->
                                            ApiClient.saveAuthToken(context, result.token)
                                            dbHelper.saveUser(
                                                LocalUser(
                                                    id = result.userId,
                                                    email = result.email,
                                                    fullName = result.fullName,
                                                    totalElo = result.totalElo,
                                                    currentRank = result.currentRank,
                                                    passwordHash = HabtrixDatabaseHelper.hashPassword(email, password)
                                                )
                                            )
                                            isLoading = false
                                            Toast.makeText(context, "Prihlásenie úspešné!", Toast.LENGTH_SHORT).show()
                                            onAuthSuccess()
                                        },
                                        onError = { msg ->
                                            isLoading = false
                                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                        }
                                    )
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = white, contentColor = black),
                        border = BorderStroke(1.dp, black),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        Text(
                            text = if (isRegisterTab) "Zaregistrovať sa" else "Prihlásiť sa",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = black
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Google Auth Button
                    Button(
                        onClick = {
                            ApiClient.googleAuth(
                                idToken = "google_test_id_token",
                                onSuccess = { result ->
                                    ApiClient.saveAuthToken(context, result.token)
                                    dbHelper.saveUser(
                                        LocalUser(
                                            id = result.userId,
                                            email = result.email,
                                            fullName = result.fullName,
                                            totalElo = result.totalElo,
                                            currentRank = result.currentRank
                                        )
                                    )
                                    Toast.makeText(context, "Prihlásený cez Google!", Toast.LENGTH_SHORT).show()
                                    onAuthSuccess()
                                },
                                onError = { msg -> Toast.makeText(context, msg, Toast.LENGTH_SHORT).show() }
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = gray_gradient, contentColor = black),
                        border = BorderStroke(1.dp, black),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        Text(
                            text = "Prihlásiť sa cez Google",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = black
                        )
                    }
                }
            }
        }
    }
}
