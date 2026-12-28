package uz.mahalla.beast.feature.profile

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import uz.mahalla.beast.core.common.userMessage
import uz.mahalla.beast.core.designsystem.art.MBIllustration
import uz.mahalla.beast.core.designsystem.components.MBAvatar
import uz.mahalla.beast.core.designsystem.components.MBCardTitle
import uz.mahalla.beast.core.designsystem.components.MBFace
import uz.mahalla.beast.core.designsystem.components.MBNotice
import uz.mahalla.beast.core.designsystem.components.MBNoticeTone
import uz.mahalla.beast.core.designsystem.components.MBPanel
import uz.mahalla.beast.core.designsystem.components.MBPrimaryButton
import uz.mahalla.beast.core.designsystem.components.MBTextField
import uz.mahalla.beast.core.designsystem.components.MBTopBar
import uz.mahalla.beast.core.designsystem.theme.MBScreen
import uz.mahalla.beast.core.designsystem.theme.MBShape
import uz.mahalla.beast.core.designsystem.theme.MBSpacing
import uz.mahalla.beast.core.designsystem.theme.readableWidth

internal class EditorActions(
    val name: (String) -> Unit,
    val username: (String) -> Unit,
    val avatar: (String) -> Unit,
    val save: () -> Unit,
    val close: () -> Unit,
)

@Composable
internal fun EditProfile(userId: String, editor: ProfileEditor, actions: EditorActions) {
    BackHandler(onBack = actions.close)
    Column(modifier = Modifier.fillMaxSize().imePadding(), horizontalAlignment = Alignment.CenterHorizontally) {
        MBTopBar(
            title = stringResource(R.string.profile_edit_title),
            subtitle = stringResource(R.string.profile_edit_subtitle),
            onBack = actions.close,
            modifier = Modifier.readableWidth(MBScreen.readable + MBScreen.horizontal * 2),
        )
        EditorFields(userId, editor, actions)
    }
}

@Composable
private fun EditorFields(userId: String, editor: ProfileEditor, actions: EditorActions) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .readableWidth(MBScreen.readable + MBScreen.horizontal * 2)
            .padding(start = MBScreen.horizontal, top = MBSpacing.xs, end = MBScreen.horizontal, bottom = MBSpacing.xl),
        verticalArrangement = Arrangement.spacedBy(MBSpacing.md),
    ) {
        MBAvatar(userId, Modifier.align(Alignment.CenterHorizontally), chosen = editor.avatar, size = 112.dp)
        MBPanel(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(MBSpacing.sm)) {
                MBCardTitle(stringResource(R.string.profile_edit_avatar))
                Faces(userId, editor, actions.avatar)
            }
        }
        MBTextField(
            value = editor.name,
            onValueChange = actions.name,
            label = stringResource(R.string.profile_edit_name),
            leadingPicture = MBIllustration.PERSON,
            enabled = !editor.saving,
            errorText = editor.nameError?.let { stringResource(it) },
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
        )
        MBTextField(
            value = editor.username,
            onValueChange = actions.username,
            label = stringResource(R.string.profile_edit_username),
            leadingPicture = MBIllustration.AT,
            supportingText = stringResource(R.string.profile_edit_username_hint),
            enabled = !editor.saving,
            errorText = editor.usernameError?.let { stringResource(it) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { actions.save() }),
        )
        editor.error?.let { MBNotice(it.userMessage(LocalContext.current), tone = MBNoticeTone.ERROR) }
        MBPrimaryButton(text = stringResource(R.string.profile_edit_save), onClick = actions.save, loading = editor.saving)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Faces(userId: String, editor: ProfileEditor, onChoose: (String) -> Unit) {
    val current = MBFace.of(userId, editor.avatar)
    FlowRow(
        modifier = Modifier.fillMaxWidth().selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(MBSpacing.xs, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(MBSpacing.xs),
    ) {
        MBFace.entries.forEachIndexed { index, face ->
            val name = stringResource(R.string.profile_edit_avatar_number, index + 1)
            Box(
                Modifier
                    .clip(MBShape.pill)
                    .selectable(face == current, enabled = !editor.saving, role = Role.RadioButton) { onChoose(face.code) }
                    .border(3.dp, if (face == current) MaterialTheme.colorScheme.onSurface else Color.Transparent, MBShape.pill)
                    .padding(5.dp)
                    .semantics { contentDescription = name },
            ) {
                MBAvatar(userId, chosen = face.code, size = 56.dp)
            }
        }
    }
}
