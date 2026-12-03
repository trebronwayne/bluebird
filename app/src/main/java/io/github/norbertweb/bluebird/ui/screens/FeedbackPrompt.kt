package io.github.norbertweb.bluebird.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.norbertweb.bluebird.AppLinks
import io.github.norbertweb.bluebird.BackgroundJobs
import io.github.norbertweb.bluebird.FeedbackOutbox
import io.github.norbertweb.bluebird.PopupSchedule
import io.github.norbertweb.bluebird.PromptOutcome
import io.github.norbertweb.bluebird.i18n.ui
import io.github.norbertweb.bluebird.ui.theme.LocalIsDarkTheme
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import kotlinx.coroutines.launch

/**
 * A short, three-step feedback conversation in the Windows 11 OOBE look.
 *
 *  1. "How's Bluebird working for you?"  → five faces (one tap)
 *  2. a follow-up that changes with the rating, plus what kind of feedback it is
 *     (experience / suggestion / problem / other) and a free-text box
 *  3. "Want a reply?" → optional email (so the developer can answer)
 *  then a thank-you. Happy users (4–5) are also offered to rate Bluebird on Uptodown.
 *
 * Delivery goes through [FeedbackOutbox], the same path as Settings → Send feedback: it is saved
 * on the device first and sent to Firebase as soon as there is a connection.
 * The rating travels in the message as "[Popup · Rating 4/5]" so you can tell these apart from
 * Settings feedback; the category is Experience / Idea / Bug / Other.
 *
 * Outcome: ACCEPTED = feedback sent, DISMISSED = closed, NEVER = "Don't ask again".
 *
 * @param preview true when opened from Settings → Accessibility: the whole flow works but nothing is
 *                saved or sent, and the schedule is not touched.
 */
@Composable
fun FeedbackPrompt(
    preview: Boolean = false,
    onFinished: (PromptOutcome) -> Unit
) {
    val ctx = LocalContext.current
    val dark = LocalIsDarkTheme.current
    val sheet = rememberOobeSheetState()
    val scope = rememberCoroutineScope()

    var outcome by remember { mutableStateOf(PromptOutcome.DISMISSED) }
    var step by rememberSaveable { mutableStateOf(0) }
    var rating by rememberSaveable { mutableStateOf(0) }
    var category by rememberSaveable { mutableStateOf(-1) }
    var message by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    var delivered by remember { mutableStateOf(false) }
    val showNever = remember { PopupSchedule.feedbackDismissals(ctx) >= PopupSchedule.SHOW_NEVER_AFTER }

    // The outbox / Firebase only know Bug · Idea · Other (same as Settings), so "My experience" is stored as
    // "Other" and named in the message tag instead: "[Popup · Rating 4/5 · Experience]".
    val categoryCodes = listOf("Other", "Idea", "Bug", "Other")
    val categoryTags = listOf("Experience", "Idea", "Bug", "Other")
    // Sensible default for the chips, chosen from the rating (they can still change it).
    val effectiveCategory = if (category >= 0) category else when {
        rating <= 2 -> 2
        rating == 3 -> 0
        else -> 1
    }
    val emailTrim = email.trim()
    val emailValid = emailTrim.isEmpty() ||
        android.util.Patterns.EMAIL_ADDRESS.matcher(emailTrim).matches()

    fun send() {
        if (sending) return
        val text = message.trim()
        val body = buildString {
            append("[Popup · Rating ").append(rating).append(" / 5 · ").append(categoryTags[effectiveCategory]).append("]")
            if (text.isNotEmpty()) append(' ').append(text)
        }
        sending = true
        scope.launch {
            if (preview) {
                // Settings preview: walk through the whole flow, but send nothing to Firebase.
                kotlinx.coroutines.delay(700)
                delivered = true
            } else {
                val item = FeedbackOutbox.create(ctx, body, emailTrim, categoryCodes[effectiveCategory])
                FeedbackOutbox.enqueue(ctx, item)
                val ok = FeedbackOutbox.trySend(ctx, item)
                if (!ok) BackgroundJobs.flushFeedbackSoon(ctx)
                delivered = ok
            }
            sending = false
            outcome = PromptOutcome.ACCEPTED
            step = 3
        }
    }

    OobeTheme(dark) {
        val w = LocalOobe.current
        val faces = listOf("😞", "🙁", "😐", "🙂", "😍")
        val catLabels = listOf(ui("My experience"), ui("Suggestion"), ui("Problem"), ui("Other"))
        val catHints = listOf(
            ui("Tell us about your experience with Bluebird so far."),
            ui("Describe the feature or change you'd like to see."),
            ui("What happened? Steps to reproduce help a lot."),
            ui("Write your message here.")
        )

        OobeSheet(
            state = sheet,
            onClosed = { onFinished(outcome) },
            canDismissByScrim = (step == 0 || step == 3) && !sending,
            onBack = {
                when {
                    sending -> Unit
                    step in 1..2 -> { step -= 1 }
                    else -> sheet.close()
                }
            }
        ) {
            val showArt = !compact || step == 0 || step == 3
            val artContent: @Composable (Dp) -> Unit = { d ->
                if (step == 3) OobeHeroArt(d, OobeIcons.Check, listOf(OobeIcons.Home, OobeIcons.Person, OobeIcons.Shield))
                else OobeLaptopArt(d)
            }

            val primaryNotNow: @Composable (Modifier) -> Unit = { m ->
                OobeLinkButton(
                    ui("Not now"),
                    {
                        outcome = PromptOutcome.DISMISSED
                        sheet.close()
                    },
                    m
                )
            }
            val primaryNext: @Composable (Modifier) -> Unit = { m ->
                OobePrimaryButton(ui("Next"), { step = 2 }, m, enabled = message.isNotBlank())
            }
            val primarySend: @Composable (Modifier) -> Unit = { m ->
                OobePrimaryButton(
                    text = when {
                        sending -> ui("Sending…")
                        emailTrim.isEmpty() -> ui("Send without email")
                        else -> ui("Send")
                    },
                    onClick = { send() },
                    modifier = m,
                    enabled = emailValid && !sending
                )
            }
            val primaryDone: @Composable (Modifier) -> Unit = { m ->
                OobePrimaryButton(ui("Done"), { sheet.close() }, m)
            }
            val primary: @Composable (Modifier) -> Unit = when (step) {
                0 -> primaryNotNow
                1 -> primaryNext
                2 -> primarySend
                else -> primaryDone
            }

            val secondaryBack: @Composable (Modifier) -> Unit = { m ->
                OobeLinkButton(ui("Back"), { if (!sending) step -= 1 }, m)
            }
            val secondaryRate: @Composable (Modifier) -> Unit = { m ->
                OobeLinkButton(
                    ui("Rate Bluebird on Uptodown"),
                    {
                        try {
                            ctx.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse(AppLinks.STORE_REVIEW_URL))
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        } catch (_: Exception) { }
                    },
                    m
                )
            }
            val secondary: (@Composable (Modifier) -> Unit)? = when {
                step == 1 || step == 2 -> secondaryBack
                step == 3 && rating >= 4 -> secondaryRate
                else -> null
            }

            val neverLink: @Composable () -> Unit = {
                OobeLinkButton(
                    ui("Don't ask again"),
                    {
                        outcome = PromptOutcome.NEVER
                        sheet.close()
                    }
                )
            }
            val ratingOnlyLink: @Composable () -> Unit = {
                OobeLinkButton(ui("Send rating only"), { send() })
            }
            val tertiary: (@Composable () -> Unit)? = when {
                step == 0 && showNever -> neverLink
                step == 1 && message.isBlank() -> ratingOnlyLink
                else -> null
            }

            OobeSheetLayout(
                art = if (showArt) artContent else null,
                primary = primary,
                secondary = secondary,
                tertiary = tertiary
            ) {
                if (preview) {
                    Row(
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .background(w.accent.copy(alpha = 0.14f))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            ui("Preview · nothing is sent"),
                            color = w.accent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                if (step in 0..2) OobeStepDots(step, 3)

                when (step) {
                    0 -> {
                        Text(
                            ui("How's Bluebird working for you?"),
                            color = w.text,
                            fontSize = if (compact) 22.sp else 26.sp,
                            lineHeight = if (compact) 28.sp else 32.sp
                        )
                        Text(
                            ui("Two quick questions. It takes under a minute and goes straight to the developer."),
                            color = w.textSecondary,
                            fontSize = 14.sp,
                            lineHeight = 20.sp
                        )
                        Row(
                            Modifier.fillMaxWidth().padding(top = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            faces.forEachIndexed { i, face ->
                                Box(
                                    Modifier
                                        .size(54.dp)
                                        .clip(CircleShape)
                                        .background(w.surface)
                                        .border(1.dp, w.surfaceBorder, CircleShape)
                                        .clickable(role = Role.Button) {
                                            rating = i + 1
                                            step = 1
                                        },
                                    contentAlignment = Alignment.Center
                                ) { Text(face, fontSize = 26.sp) }
                            }
                        }
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(ui("Not great"), color = w.textTertiary, fontSize = 11.sp)
                            Text(ui("Love it"), color = w.textTertiary, fontSize = 11.sp)
                        }
                    }

                    1 -> {
                        Text(
                            when {
                                rating <= 2 -> ui("Sorry it hasn't been great. What went wrong?")
                                rating == 3 -> ui("Thanks! What would make it better?")
                                else -> ui("Glad you like it! What should we build next?")
                            },
                            color = w.text,
                            fontSize = if (compact) 20.sp else 24.sp,
                            lineHeight = if (compact) 26.sp else 30.sp
                        )
                        catLabels.chunked(2).forEachIndexed { rowIndex, rowLabels ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                rowLabels.forEachIndexed { colIndex, label ->
                                    val idx = rowIndex * 2 + colIndex
                                    FeedbackChip(
                                        label = label,
                                        selected = effectiveCategory == idx,
                                        onClick = { category = idx },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                        OobeTextField(
                            value = message,
                            onValueChange = { if (it.length <= 1000) message = it },
                            placeholder = catHints[effectiveCategory],
                            singleLine = false,
                            minHeight = 110.dp
                        )
                        Text(
                            "${message.length}/1000",
                            color = w.textTertiary,
                            fontSize = 11.sp,
                            textAlign = TextAlign.End,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    2 -> {
                        Text(
                            ui("Want a reply?"),
                            color = w.text,
                            fontSize = if (compact) 22.sp else 26.sp,
                            lineHeight = if (compact) 28.sp else 32.sp
                        )
                        Text(
                            ui("Leave your email and the developer can write back. It's optional, and it's only used to answer you."),
                            color = w.textSecondary,
                            fontSize = 14.sp,
                            lineHeight = 20.sp
                        )
                        OobeTextField(
                            value = email,
                            onValueChange = { email = it },
                            placeholder = ui("name@example.com"),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Email,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(onDone = { if (emailValid) send() })
                        )
                        if (!emailValid) {
                            Text(ui("That doesn't look like an email address."), color = w.danger, fontSize = 12.sp)
                        }
                    }

                    else -> {
                        Text(
                            ui("Thank you!"),
                            color = w.text,
                            fontSize = if (compact) 22.sp else 26.sp,
                            lineHeight = if (compact) 28.sp else 32.sp
                        )
                        Text(
                            if (delivered) ui("Your feedback is on its way to the developer.")
                            else ui("Saved on this device. It will be sent automatically when you're online."),
                            color = w.textSecondary,
                            fontSize = 14.sp,
                            lineHeight = 20.sp
                        )
                        if (emailTrim.isNotEmpty()) {
                            Text(
                                "${ui("If a reply is needed it will go to")} $emailTrim.",
                                color = w.textSecondary,
                                fontSize = 14.sp,
                                lineHeight = 20.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FeedbackChip(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val w = LocalOobe.current
    val shape = RoundedCornerShape(6.dp)
    Box(
        modifier
            .heightIn(min = 44.dp)
            .clip(shape)
            .background(if (selected) w.accent.copy(alpha = 0.16f) else w.surface)
            .border(1.dp, if (selected) w.accent else w.surfaceBorder, shape)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            color = if (selected) w.accent else w.text,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1
        )
    }
}
