package com.example.habtrix.UI

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.habtrix.Data.Dataclasses.Chat
import com.example.habtrix.Data.Dataclasses.KackoContact
import com.example.habtrix.Data.Dataclasses.Telephones
import com.example.habtrix.R
import com.example.habtrix.resources.Res
import com.example.habtrix.resources.back
import org.jetbrains.compose.resources.painterResource

@Composable
fun ProfesinalHelpScreen(
    onMenuClick: () -> Unit = {},
    onBackClick: () -> Unit = {}
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val uriHandler = LocalUriHandler.current

    val telephoneList = listOf(
        Telephones(
            title = "Linka detskej istoty",
            time = stringResource(R.string.help_nonstop_free),
            phoneNumber = "116 123"
        ),
        Telephones(
            title = "Krízová linka pomoci",
            time = stringResource(R.string.help_krizova_linka),
            phoneNumber = "0800 500 333"
        ),
        Telephones(
            title = "Liga za duševné zdravie človeka",
            time = stringResource(R.string.help_nonstop_free),
            phoneNumber = "0800 800 566"
        )
    )

    val kackoList = listOf(
        KackoContact("kackoba@ipcko.sk", "Bratislavský kraj"),
        KackoContact("kackonr@ipcko.sk", "Nitriansky kraj"),
        KackoContact("kackobb@ipcko.sk", "Banskobystrický kraj"),
        KackoContact("kackott@ipcko.sk", "Trnavský kraj"),
        KackoContact("kackoke@ipcko.sk", "Košický kraj"),
        KackoContact("kackopo@ipcko.sk", "Prešovský kraj"),
        KackoContact("kackoza@ipcko.sk", "Žilinský kraj"),
        KackoContact("kackotn@ipcko.sk", "Trenčiansky kraj")
    )

    val ChatList = listOf(
        Chat("IPčko", "", "ipcko.sk"),
        Chat("Krízavá linka pomoci", "", "www.krizovalinkapomoci.sk"),
        Chat("Nepanikař", "Po - Pia 16-22h", "nepanikar.eu"),
        Chat("Viac ako nick", "", "viacakonick.gov.sk"),
        Chat("Linka detskej dôvery", "Po- Pia 9-19h", "linkadetskejdovery.sk")
    )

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
                Surface(
                    onClick = onMenuClick,
                    shape = RectangleShape,
                    color = if (ThemeManager.isDarkMode) androidx.compose.ui.graphics.Color(0xFF2C2C2C) else white,
                    border = BorderStroke(1.dp, ThemeManager.cardBorderColor),
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp)
                    ) {
                        HamburgerIcon(
                            modifier = Modifier.size(24.dp, 18.dp),
                            color = ThemeManager.textColor
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.help_title),
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = ThemeManager.textColor
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    ThemeToggleButton()
                    IconButton(onClick = onBackClick) {
                        Icon(
                            painter = painterResource(Res.drawable.back),
                            contentDescription = "Späť",
                            tint = ThemeManager.iconColor,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }
            }

            // Box 1 - Telefón Section
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = white,
                border = BorderStroke(1.5.dp, ThemeManager.cardBorderColor),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Text(
                        text = stringResource(R.string.help_phone_section),
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = black
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        telephoneList.forEach { phoneItem ->
                            TelephoneCard(
                                item = phoneItem,
                                onClick = {
                                    clipboardManager.setText(AnnotatedString(phoneItem.phoneNumber))
                                    val toastMsg = context.getString(R.string.help_copied_toast, phoneItem.phoneNumber)
                                    Toast.makeText(
                                        context,
                                        toastMsg,
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Box 2 - Káčko Section
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = white,
                border = BorderStroke(1.5.dp, ThemeManager.cardBorderColor),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Text(
                        text = stringResource(R.string.help_kacko_section),
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = black
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = stringResource(R.string.help_kacko_desc),
                        fontSize = 15.sp,
                        color = black
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        kackoList.forEach { contact ->
                            KackoCard(
                                item = contact,
                                onCopyClick = {
                                    clipboardManager.setText(AnnotatedString(contact.email))
                                    val toastMsg = context.getString(R.string.help_email_copied_toast, contact.email)
                                    Toast.makeText(
                                        context,
                                        toastMsg,
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        IpckoLinkText()
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Box 3 - Chat Section
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = white,
                border = BorderStroke(1.5.dp, ThemeManager.cardBorderColor),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Text(
                        text = stringResource(R.string.help_chat_section),
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = black
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        ChatList.forEach { chat ->
                            ChatCard(
                                item = chat,
                                onClick = {
                                    val fullUrl = if (chat.link.startsWith("http://") || chat.link.startsWith("https://")) {
                                        chat.link
                                    } else {
                                        "https://${chat.link}"
                                    }
                                    try {
                                        uriHandler.openUri(fullUrl)
                                    } catch (_: Exception) {
                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(fullUrl))
                                        context.startActivity(intent)
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TelephoneCard(
    item: Telephones,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = gray_gradient,
        border = BorderStroke(1.dp, ThemeManager.cardBorderColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = item.title,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = black
                )
                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = item.time,
                    fontSize = 14.sp,
                    color = gray_text
                )
            }

            Text(
                text = item.phoneNumber,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = black,
                modifier = Modifier.padding(start = 8.dp)
            )
        }
    }
}

@Composable
private fun KackoCard(
    item: KackoContact,
    onCopyClick: () -> Unit
) {
    Surface(
        onClick = onCopyClick,
        shape = RoundedCornerShape(12.dp),
        color = gray_gradient,
        border = BorderStroke(1.dp, ThemeManager.cardBorderColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val annotatedEmail = buildAnnotatedString {
                withLink(
                    LinkAnnotation.Url(
                        url = "https://ipcko.sk",
                        styles = TextLinkStyles(
                            style = SpanStyle(
                                color = black,
                                fontWeight = FontWeight.Bold,
                                textDecoration = TextDecoration.Underline
                            )
                        )
                    )
                ) {
                    append(item.email)
                }
            }

            Text(
                text = annotatedEmail,
                fontSize = 14.sp,
                modifier = Modifier.width(140.dp)
            )

            Text(
                text = "(${item.region})",
                fontSize = 13.sp,
                color = gray_text,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun ChatCard(
    item: Chat,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = gray_gradient,
        border = BorderStroke(1.dp, ThemeManager.cardBorderColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Text(
                text = item.name,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = black
            )

            Spacer(modifier = Modifier.height(2.dp))

            if (item.time.isNullOrBlank()) {
                Text(
                    text = item.link,
                    fontSize = 14.sp,
                    color = gray_text,
                    textDecoration = TextDecoration.Underline
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        text = item.time,
                        fontSize = 14.sp,
                        color = gray_text
                    )

                    Text(
                        text = item.link,
                        fontSize = 14.sp,
                        color = gray_text,
                        textDecoration = TextDecoration.Underline
                    )
                }
            }
        }
    }
}

@Composable
fun IpckoLinkText() {
    val allAddressesPrefix = stringResource(R.string.help_all_addresses)
    val annotatedString = buildAnnotatedString {
        append(allAddressesPrefix)

        withLink(
            LinkAnnotation.Url(
                url = "https://ipcko.sk",
                styles = TextLinkStyles(
                    style = SpanStyle(
                        color = gray,
                        textDecoration = TextDecoration.Underline
                    )
                )
            )
        ) {
            append("ipcko.sk")
        }
    }

    Text(
        text = annotatedString,
        fontSize = 15.sp,
        color = black
    )
}

@Preview
@Composable
fun ProfesinalHelpScreenPreview() {
    ProfesinalHelpScreen()
}
