package com.spygame.compose.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spygame.compose.data.auth.AuthRepository
import com.spygame.compose.data.auth.AuthResult
import com.spygame.compose.data.auth.RecoveryLookupResult
import com.spygame.compose.ui.theme.BgCard
import com.spygame.compose.ui.theme.BgPrimary
import com.spygame.compose.ui.theme.BgSurface
import com.spygame.compose.ui.theme.BorderSubtle
import com.spygame.compose.ui.theme.CyanAccent
import com.spygame.compose.ui.theme.GreenAccent
import com.spygame.compose.ui.theme.RedAccent
import com.spygame.compose.ui.theme.TextMuted
import com.spygame.compose.ui.theme.TextPrimary
import kotlinx.coroutines.launch

private enum class AuthMode(val label: String) {
    LOGIN("LOGIN"),
    REGISTER("REGISTER"),
    RECOVER("RECOVER")
}

private val PRESET_SECURITY_QUESTIONS = listOf(
    "What is your mother's maiden name?",
    "What was the name of your first pet?",
    "What city were you born in?",
    "What was the name of your elementary school?",
    "What is your favorite childhood nickname?",
    "What was the model of your first car?"
)

@Composable
fun LoginScreen(
    authRepository: AuthRepository,
    onBack: () -> Unit,
    onLoginSuccess: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var mode by remember { mutableStateOf(AuthMode.LOGIN) }
    var isBusy by remember { mutableStateOf(false) }

    // Login & Register fields
    var operatorId by remember { mutableStateOf("") }
    var passphrase by remember { mutableStateOf("") }
    var showPassphrase by remember { mutableStateOf(false) }
    var selectedQuestion by remember { mutableStateOf(PRESET_SECURITY_QUESTIONS[0]) }
    var questionDropdownExpanded by remember { mutableStateOf(false) }
    var securityAnswer by remember { mutableStateOf("") }

    // Recovery fields
    var recoveryStep by remember { mutableIntStateOf(1) }
    var recoveryId by remember { mutableStateOf("") }
    var recoveredQuestion by remember { mutableStateOf("") }
    var recoveryAnswer by remember { mutableStateOf("") }
    var newPassphrase by remember { mutableStateOf("") }
    var showNewPassphrase by remember { mutableStateOf(false) }

    // Feedback banners
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var successMsg by remember { mutableStateOf<String?>(null) }

    fun switchMode(next: AuthMode) {
        mode = next
        errorMsg = null
        successMsg = null
        recoveryStep = 1
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = CyanAccent,
        unfocusedBorderColor = BorderSubtle,
        focusedLabelColor = CyanAccent,
        unfocusedLabelColor = TextMuted,
        focusedTextColor = TextPrimary,
        unfocusedTextColor = TextPrimary,
        cursorColor = CyanAccent,
        focusedContainerColor = BgSurface,
        unfocusedContainerColor = BgSurface
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgPrimary)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        // Top bar: Back
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Start,
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = onBack,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, BorderSubtle),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "BACK",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        // Header
        Text(
            text = "SECURITY CLEARANCE",
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp,
            letterSpacing = 2.5.sp,
            color = TextMuted
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "OPERATOR AUTHENTICATION",
            fontFamily = FontFamily.Monospace,
            fontSize = 22.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 1.sp,
            color = CyanAccent
        )

        Spacer(modifier = Modifier.height(20.dp))

        // Mode Tabs
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AuthMode.entries.forEach { tab ->
                val selected = mode == tab
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .clickable(enabled = !isBusy) { switchMode(tab) },
                    shape = RoundedCornerShape(8.dp),
                    color = if (selected) CyanAccent.copy(alpha = 0.16f) else BgCard,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (selected) CyanAccent else BorderSubtle
                    )
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = tab.label,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) CyanAccent else TextMuted
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Error / Success Banners
        errorMsg?.let { msg ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                shape = RoundedCornerShape(8.dp),
                color = RedAccent.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, RedAccent.copy(alpha = 0.6f))
            ) {
                Text(
                    text = msg,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = RedAccent,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
        successMsg?.let { msg ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                shape = RoundedCornerShape(8.dp),
                color = GreenAccent.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, GreenAccent.copy(alpha = 0.6f))
            ) {
                Text(
                    text = msg,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = GreenAccent,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        // Card Form
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = BgCard,
            border = BorderStroke(1.dp, BorderSubtle)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when (mode) {
                    AuthMode.LOGIN -> {
                        OutlinedTextField(
                            value = operatorId,
                            onValueChange = { operatorId = it },
                            label = { Text("OPERATOR ID", fontFamily = FontFamily.Monospace, fontSize = 11.sp) },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = passphrase,
                            onValueChange = { passphrase = it },
                            label = { Text("PASSPHRASE", fontFamily = FontFamily.Monospace, fontSize = 11.sp) },
                            singleLine = true,
                            visualTransformation = if (showPassphrase) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showPassphrase = !showPassphrase }) {
                                    Icon(
                                        imageVector = if (showPassphrase) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = "Toggle passphrase visibility",
                                        tint = TextMuted
                                    )
                                }
                            },
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                scope.launch {
                                    isBusy = true
                                    errorMsg = null
                                    successMsg = null
                                    when (val res = authRepository.login(operatorId, passphrase)) {
                                        is AuthResult.Success -> onLoginSuccess(res.operatorId)
                                        is AuthResult.Error -> errorMsg = res.message
                                    }
                                    isBusy = false
                                }
                            },
                            enabled = !isBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CyanAccent, contentColor = BgPrimary)
                        ) {
                            if (isBusy) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = BgPrimary, strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Default.Shield, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("AUTHENTICATE", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    AuthMode.REGISTER -> {
                        OutlinedTextField(
                            value = operatorId,
                            onValueChange = { operatorId = it },
                            label = { Text("NEW OPERATOR ID", fontFamily = FontFamily.Monospace, fontSize = 11.sp) },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = passphrase,
                            onValueChange = { passphrase = it },
                            label = { Text("PASSPHRASE", fontFamily = FontFamily.Monospace, fontSize = 11.sp) },
                            singleLine = true,
                            visualTransformation = if (showPassphrase) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showPassphrase = !showPassphrase }) {
                                    Icon(
                                        imageVector = if (showPassphrase) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = "Toggle passphrase visibility",
                                        tint = TextMuted
                                    )
                                }
                            },
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Security Question Dropdown
                        Box(modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = selectedQuestion,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("SECURITY QUESTION", fontFamily = FontFamily.Monospace, fontSize = 11.sp) },
                                trailingIcon = {
                                    Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = CyanAccent)
                                },
                                colors = fieldColors,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .clickable { questionDropdownExpanded = true }
                            )
                            DropdownMenu(
                                expanded = questionDropdownExpanded,
                                onDismissRequest = { questionDropdownExpanded = false },
                                modifier = Modifier.background(BgSurface)
                            ) {
                                PRESET_SECURITY_QUESTIONS.forEach { q ->
                                    DropdownMenuItem(
                                        text = { Text(q, color = TextPrimary, fontSize = 13.sp) },
                                        onClick = {
                                            selectedQuestion = q
                                            questionDropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = securityAnswer,
                            onValueChange = { securityAnswer = it },
                            label = { Text("SECURITY ANSWER", fontFamily = FontFamily.Monospace, fontSize = 11.sp) },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Button(
                            onClick = {
                                scope.launch {
                                    isBusy = true
                                    errorMsg = null
                                    successMsg = null
                                    when (val res = authRepository.register(operatorId, passphrase, selectedQuestion, securityAnswer)) {
                                        is AuthResult.Success -> {
                                            successMsg = res.message
                                            passphrase = ""
                                            securityAnswer = ""
                                            mode = AuthMode.LOGIN
                                        }
                                        is AuthResult.Error -> errorMsg = res.message
                                    }
                                    isBusy = false
                                }
                            },
                            enabled = !isBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CyanAccent, contentColor = BgPrimary)
                        ) {
                            if (isBusy) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = BgPrimary, strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("ENROLL OPERATOR", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    AuthMode.RECOVER -> {
                        if (recoveryStep == 1) {
                            OutlinedTextField(
                                value = recoveryId,
                                onValueChange = { recoveryId = it },
                                label = { Text("OPERATOR ID TO RECOVER", fontFamily = FontFamily.Monospace, fontSize = 11.sp) },
                                singleLine = true,
                                colors = fieldColors,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = {
                                    scope.launch {
                                        isBusy = true
                                        errorMsg = null
                                        successMsg = null
                                        when (val res = authRepository.lookupSecurityQuestion(recoveryId)) {
                                            is RecoveryLookupResult.Found -> {
                                                recoveryId = res.operatorId
                                                recoveredQuestion = res.securityQuestion
                                                recoveryStep = 2
                                            }
                                            is RecoveryLookupResult.Error -> errorMsg = res.message
                                        }
                                        isBusy = false
                                    }
                                },
                                enabled = !isBusy,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp),
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = CyanAccent, contentColor = BgPrimary)
                            ) {
                                if (isBusy) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = BgPrimary, strokeWidth = 2.dp)
                                } else {
                                    Text("FETCH SECURITY QUESTION", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                                }
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = BgSurface,
                                border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = "SECURITY CHALLENGE (${recoveryId.uppercase()})",
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 10.sp,
                                        color = CyanAccent
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = recoveredQuestion,
                                        fontSize = 13.sp,
                                        color = TextPrimary
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = recoveryAnswer,
                                onValueChange = { recoveryAnswer = it },
                                label = { Text("SECURITY ANSWER", fontFamily = FontFamily.Monospace, fontSize = 11.sp) },
                                singleLine = true,
                                colors = fieldColors,
                                modifier = Modifier.fillMaxWidth()
                            )

                            OutlinedTextField(
                                value = newPassphrase,
                                onValueChange = { newPassphrase = it },
                                label = { Text("NEW PASSPHRASE", fontFamily = FontFamily.Monospace, fontSize = 11.sp) },
                                singleLine = true,
                                visualTransformation = if (showNewPassphrase) VisualTransformation.None else PasswordVisualTransformation(),
                                trailingIcon = {
                                    IconButton(onClick = { showNewPassphrase = !showNewPassphrase }) {
                                        Icon(
                                            imageVector = if (showNewPassphrase) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                            contentDescription = "Toggle new passphrase visibility",
                                            tint = TextMuted
                                        )
                                    }
                                },
                                colors = fieldColors,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Button(
                                onClick = {
                                    scope.launch {
                                        isBusy = true
                                        errorMsg = null
                                        successMsg = null
                                        when (val res = authRepository.resetPassphrase(recoveryId, recoveryAnswer, newPassphrase)) {
                                            is AuthResult.Success -> {
                                                successMsg = res.message
                                                operatorId = res.operatorId
                                                passphrase = ""
                                                recoveryAnswer = ""
                                                newPassphrase = ""
                                                recoveryStep = 1
                                                mode = AuthMode.LOGIN
                                            }
                                            is AuthResult.Error -> errorMsg = res.message
                                        }
                                        isBusy = false
                                    }
                                },
                                enabled = !isBusy,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp),
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, contentColor = BgPrimary)
                            ) {
                                if (isBusy) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = BgPrimary, strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Default.LockReset, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("RESET PASSPHRASE", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
