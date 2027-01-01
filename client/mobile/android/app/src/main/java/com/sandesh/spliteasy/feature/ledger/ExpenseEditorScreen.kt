package com.sandesh.spliteasy.feature.ledger

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import com.sandesh.spliteasy.R
import com.sandesh.spliteasy.core.money.formatMoney
import com.sandesh.spliteasy.data.remote.dto.ExpenseParticipant
import com.sandesh.spliteasy.data.remote.dto.ExpenseRequest
import com.sandesh.spliteasy.data.remote.dto.GroupDTO
import com.sandesh.spliteasy.data.repository.LedgerMember
import io.github.sandeshyele2000.popkit.components.*
import io.github.sandeshyele2000.popkit.components.PopKitIllustration
import io.github.sandeshyele2000.popkit.theme.PopKitSpacing
import io.github.sandeshyele2000.popkit.theme.PopKitTheme
import java.math.BigDecimal
import java.text.DecimalFormatSymbols
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Currency
import java.util.Locale

@Composable
internal fun ExpenseEditorScreen(
    state: ExpenseEditorState,
    editing: Boolean,
    viewerId: Long,
    onBack: () -> Unit,
    onGroup: (Long) -> Unit,
    onLoadMore: () -> Unit,
    onReload: () -> Unit,
    onSave: (ExpenseRequest?) -> Unit,
    onPhoto: (Uri, (String) -> Unit) -> Unit = { _, _ -> },
    loadPhoto: suspend (String) -> ByteArray = { error("Photo loader unavailable") },
) {
    val scrollState = rememberScrollState()
    val density = LocalDensity.current
    var footerHeight by remember { mutableIntStateOf(0) }
    LaunchedEffect(state.group?.id, state.original?.version) { scrollState.scrollTo(0) }
    var confirmLeave by rememberSaveable { mutableStateOf(false) }
    var hasDraft by rememberSaveable { mutableStateOf(false) }
    val leave = { if (state.pendingCreate || hasDraft) confirmLeave = true else onBack() }
    BackHandler(enabled = state.busy || state.pendingCreate || hasDraft) {
        if (!state.busy) leave()
    }
    PopKitScreen(
        title = stringResource(if (editing) R.string.edit_expense else R.string.add_expense),
        floatingActionsBottomPadding =
            if (state.group != null && !state.pendingCreate) with(density) { footerHeight.toDp() }
            else PopKitSpacing.none,
        onBack = leave.takeUnless { state.busy },
        isRefreshing = state.refreshing,
        refreshEnabled = !state.busy,
        onRefresh = onReload.takeIf { state.group == null || state.conflict },
    ) {
        Column(
            Modifier.fillMaxSize().imePadding(),
            verticalArrangement = Arrangement.spacedBy(PopKitSpacing.itemGap),
        ) {
            if (state.busy && state.group == null)
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    PopKitProgressIndicator(Modifier.padding(PopKitSpacing.screenPadding))
                }
            if (state.failed) {
                if (state.group == null && !state.pendingCreate)
                    PopKitIllustration(
                        painterResource(R.drawable.mascot_retry),
                        null,
                        Modifier.fillMaxWidth(),
                        size = PopKitTheme.dimensions.illustrationCompact,
                    )
                PopKitText(
                    stringResource(
                        when {
                            state.pendingCreate -> R.string.expense_pending
                            state.conflict -> R.string.expense_conflict
                            else -> R.string.ledger_request_failed
                        }
                    ),
                    color = PopKitTheme.colors.error,
                    modifier = Modifier.padding(PopKitSpacing.screenPadding).fillMaxWidth(),
                    textAlign = TextAlign.Center,
                )
            }
            val group = state.group
            when {
                group == null && !editing ->
                    Column(
                        Modifier.weight(1f)
                            .verticalScroll(scrollState)
                            .padding(PopKitSpacing.screenPadding),
                        verticalArrangement = Arrangement.spacedBy(PopKitSpacing.itemGap),
                    ) {
                        PopKitText(
                            stringResource(R.string.expense_select_group),
                            style = PopKitTheme.typography.titleLarge,
                        )
                        state.groups.forEach { item ->
                            PopKitCard(
                                Modifier.fillMaxWidth(),
                                onClick = { onGroup(item.id) },
                                enabled = !state.busy,
                            ) {
                                PopKitText(item.name, style = PopKitTheme.typography.titleMedium)
                            }
                        }
                        if (state.moreGroups)
                            LedgerButton(R.string.load_more_groups, onLoadMore, !state.busy)
                        if (state.groups.isEmpty() && !state.busy && !state.failed) {
                            PopKitIllustration(
                                painterResource(R.drawable.mascot_empty_groups),
                                null,
                                Modifier.fillMaxWidth(),
                                size = PopKitTheme.dimensions.illustrationCompact,
                            )

                            PopKitText(stringResource(R.string.expense_no_group))
                        }
                    }
                group != null && state.pendingCreate ->
                    Column(Modifier.padding(PopKitSpacing.screenPadding)) {
                        if (state.busy) {
                            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                PopKitProgressIndicator()
                            }
                            PopKitText(stringResource(R.string.expense_saving))
                        } else {
                            LedgerButton(
                                R.string.expense_retry_same,
                                { onSave(null) },
                                style = PopKitButtonStyle.Primary,
                                elevated = true,
                            )
                        }
                    }
                group != null ->
                    key(group.id, state.original?.version) {
                        ExpenseForm(
                            group,
                            state,
                            viewerId,
                            onSave,
                            onPhoto,
                            loadPhoto,
                            scrollState,
                            onDraftChanged = { hasDraft = true },
                            onFooterHeightChanged = { footerHeight = it },
                        )
                    }
            }
        }
    }
    if (confirmLeave) {
        PopKitModal(
            title =
                stringResource(
                    if (state.pendingCreate) R.string.expense_leave_pending
                    else R.string.expense_discard
                ),
            onDismissRequest = { confirmLeave = false },
            actions = {
                PopKitButton(
                    stringResource(R.string.expense_keep_editing),
                    { confirmLeave = false },
                    style = PopKitButtonStyle.Text,
                )
                PopKitButton(
                    stringResource(
                        if (state.pendingCreate) R.string.expense_leave_pending
                        else R.string.expense_discard
                    ),
                    onBack,
                    style = PopKitButtonStyle.Danger,
                )
            },
        ) {
            PopKitText(
                stringResource(
                    if (state.pendingCreate) R.string.expense_leave_pending_message
                    else R.string.expense_discard_message
                )
            )
        }
    }
}

@Composable
private fun ExpenseForm(
    group: GroupDTO,
    state: ExpenseEditorState,
    viewerId: Long,
    onSave: (ExpenseRequest) -> Unit,
    onPhoto: (Uri, (String) -> Unit) -> Unit,
    loadPhoto: suspend (String) -> ByteArray,
    scrollState: ScrollState,
    onDraftChanged: () -> Unit,
    onFooterHeightChanged: (Int) -> Unit,
) {
    val original = state.original
    val focus = LocalFocusManager.current
    val members = state.members.sortedBy { it.id }
    val locale = LocalConfiguration.current.locales[0]
    var notes by rememberSaveable { mutableStateOf(original?.notes.orEmpty()) }
    var photos by rememberSaveable { mutableStateOf(ArrayList(original?.photos.orEmpty())) }
    var selectedPhoto by rememberSaveable { mutableStateOf<String?>(null) }
    selectedPhoto?.let { id ->
        ExpensePhotoDialog(id, { loadPhoto(id) }, { selectedPhoto = null })
    }
    val picker =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            uri?.let {
                onPhoto(it) { id ->
                    photos = ArrayList(photos + id)
                    onDraftChanged()
                }
            }
        }
    var description by rememberSaveable { mutableStateOf(original?.description.orEmpty()) }
    var amount by rememberSaveable {
        mutableStateOf(original?.amount?.let { amountInput(it, group.currency) }.orEmpty())
    }
    var date by rememberSaveable {
        mutableStateOf(original?.expenseDate ?: LocalDate.now().toString())
    }
    var payerId by rememberSaveable {
        mutableStateOf(
            original?.paidBy
                ?: members.firstOrNull { it.id == viewerId }?.id
                ?: members.firstOrNull()?.id
        )
    }
    var category by rememberSaveable {
        mutableStateOf(
            LedgerCategory.entries.firstOrNull {
                it.value.equals(original?.category, ignoreCase = true)
            } ?: LedgerCategory.Other
        )
    }
    var categoryDetail by rememberSaveable { mutableStateOf(original?.categoryDetail.orEmpty()) }
    var split by rememberSaveable {
        mutableStateOf(
            if (original != null && original.splitType != "equal") ExpenseSplit.Exact
            else ExpenseSplit.Equal
        )
    }
    var selectedIds by rememberSaveable {
        mutableStateOf(ArrayList(original?.shares?.map { it.userId } ?: members.map { it.id }))
    }
    var shareAmounts by rememberSaveable {
        mutableStateOf(
            ArrayList(
                members.map { member ->
                    original
                        ?.shares
                        ?.firstOrNull { it.userId == member.id }
                        ?.amount
                        ?.let { amountInput(it, group.currency) }
                        .orEmpty()
                }
            )
        )
    }
    var percentages by rememberSaveable { mutableStateOf(ArrayList(members.map { "" })) }
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    var submitted by rememberSaveable { mutableStateOf(false) }
    var confirm by rememberSaveable { mutableStateOf(false) }
    val enabled = !state.busy && !state.conflict
    val total = parseMinorUnits(amount, group.currency, locale)?.takeIf { it > 0 }
    val validDate = runCatching { LocalDate.parse(date).year in 1..9999 }.getOrDefault(false)
    val participants = members.mapIndexedNotNull { index, member ->
        if (member.id !in selectedIds) null
        else
            when (split) {
                ExpenseSplit.Equal -> ExpenseParticipant(member.id)
                ExpenseSplit.Exact ->
                    ExpenseParticipant(
                        member.id,
                        amount =
                            parseMinorUnits(
                                shareAmounts.getOrElse(index) { "" },
                                group.currency,
                                locale,
                            ),
                    )
                ExpenseSplit.Percentage ->
                    ExpenseParticipant(
                        member.id,
                        basisPoints =
                            parseDecimalUnits(
                                percentages.getOrElse(index) { "" },
                                2,
                                locale,
                                10_000,
                            ),
                    )
            }
    }
    val validSplit =
        when (split) {
            ExpenseSplit.Equal -> true
            ExpenseSplit.Exact ->
                participants.all { it.amount != null } &&
                    participants.sumOf { it.amount ?: 0 } == total
            ExpenseSplit.Percentage ->
                participants.all { it.basisPoints != null } &&
                    participants.sumOf { it.basisPoints ?: 0 } == 10_000L
        }
    val descriptionValid =
        description.trim().let { it.isNotEmpty() && it.codePointCount(0, it.length) <= 500 }
    val valid =
        (category != LedgerCategory.Other ||
            categoryDetail.codePointCount(0, categoryDetail.length) <= 80) &&
            notes.codePointCount(0, notes.length) <= 5000 &&
            descriptionValid &&
            total != null &&
            validDate &&
            payerId != null &&
            participants.isNotEmpty() &&
            validSplit

    Column(Modifier.fillMaxSize()) {
        Column(
            Modifier.weight(1f).verticalScroll(scrollState).padding(PopKitSpacing.screenPadding),
            verticalArrangement = Arrangement.spacedBy(PopKitSpacing.sectionGap),
        ) {
            PopKitText(
                group.name,
                style = PopKitTheme.typography.bodyMedium,
                color = PopKitTheme.colors.onSurfaceVariant,
            )
            Column(verticalArrangement = Arrangement.spacedBy(PopKitSpacing.itemGap)) {
                PopKitText(
                    stringResource(R.string.expense_details),
                    style = PopKitTheme.typography.titleLarge,
                )
                PopKitTextField(
                    value = description,
                    onValueChange = {
                        description = it
                        onDraftChanged()
                    },
                    labelText = stringResource(R.string.expense_description),
                    enabled = enabled,
                    isError = submitted && !descriptionValid,
                    supportingText =
                        if (submitted && !descriptionValid) {
                            { PopKitText(stringResource(R.string.expense_description_error)) }
                        } else null,
                    modifier = Modifier.fillMaxWidth(),
                )
                PopKitTextField(
                    value = amount,
                    onValueChange = {
                        amount = it
                        onDraftChanged()
                    },
                    labelText = stringResource(R.string.expense_amount),
                    trailingIcon = {
                        PopKitText(
                            group.currency,
                            style = PopKitTheme.typography.labelLarge,
                            modifier = Modifier.padding(horizontal = PopKitSpacing.medium),
                        )
                    },
                    keyboardOptions =
                        KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                            imeAction = ImeAction.Done,
                        ),
                    keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
                    enabled = enabled,
                    isError = submitted && total == null,
                    supportingText =
                        if (submitted && total == null) {
                            { PopKitText(stringResource(R.string.expense_amount_error)) }
                        } else null,
                    modifier = Modifier.fillMaxWidth(),
                )
                PopKitTextArea(
                    notes,
                    {
                        notes = it
                        onDraftChanged()
                    },
                    label = stringResource(R.string.expense_notes),
                    maxCharacters = 5000,
                    enabled = enabled,
                    isError = notes.codePointCount(0, notes.length) > 5000,
                )
                PopKitButton(
                    stringResource(R.string.expense_add_photo),
                    {
                        picker.launch(arrayOf("image/jpeg", "image/png"))
                    },
                    enabled = enabled && photos.size < 3,
                    style = PopKitButtonStyle.Secondary,
                    elevated = false,
                )
                PopKitText(
                    stringResource(R.string.expense_photo_hint),
                    style = PopKitTheme.typography.bodySmall,
                    color = PopKitTheme.colors.onSurfaceVariant,
                )
                if (photos.isNotEmpty()) {
                    ExpensePhotoGallery(
                        photos,
                        loadPhoto,
                        onOpen = { selectedPhoto = it },
                        onRemove = { id ->
                            photos = ArrayList(photos - id)
                            onDraftChanged()
                        },
                        enabled = enabled,
                    )
                }
                val dateLabel = runCatching {
                    LocalDate.parse(date)
                        .format(
                            DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)
                        )
                }
                    .getOrDefault(date)
                PopKitButton(
                    stringResource(R.string.expense_date_action, dateLabel),
                    onClick = { showDatePicker = true },
                    enabled = enabled,
                    style = PopKitButtonStyle.Secondary,
                    modifier = Modifier.fillMaxWidth(),
                    elevated = false,
                )
                PopKitSelect(
                    stringResource(R.string.ledger_category),
                    LedgerCategory.entries.drop(1),
                    category,
                    {
                        category = it
                        onDraftChanged()
                    },
                    { stringResource(it.label) },
                    enabled = enabled,
                    leadingContent = { CategoryIcon(it) },
                )
                if (category == LedgerCategory.Other) {
                    PopKitTextField(
                        categoryDetail,
                        {
                            categoryDetail = it
                            onDraftChanged()
                        },
                        labelText = stringResource(R.string.expense_category_detail),
                        modifier = Modifier.fillMaxWidth(),
                        enabled = enabled,
                        isError = categoryDetail.codePointCount(0, categoryDetail.length) > 80,
                    )
                    PopKitText(
                        stringResource(R.string.expense_category_detail_help),
                        style = PopKitTheme.typography.bodySmall,
                        color = PopKitTheme.colors.onSurfaceVariant,
                    )
                }
                members
                    .firstOrNull { it.id == payerId }
                    ?.let { payer ->
                        PopKitSelect(
                            label = stringResource(R.string.expense_payer),
                            options = members,
                            selected = payer,
                            onSelected = {
                                payerId = it.id
                                onDraftChanged()
                            },
                            optionLabel = { memberLabel(it.id, members) },
                            enabled = enabled,
                            leadingContent = { MemberAvatar(it) },
                        )
                    }
            }
            Column(verticalArrangement = Arrangement.spacedBy(PopKitSpacing.itemGap)) {
                PopKitText(
                    stringResource(R.string.expense_split),
                    style = PopKitTheme.typography.titleLarge,
                )
                PopKitTabs(
                    items =
                        ExpenseSplit.entries.map { PopKitTabItem(it, stringResource(it.label)) },
                    selected = split,
                    onSelect = {
                        split = it
                        onDraftChanged()
                    },
                    enabled = enabled,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (original?.splitType == "percentage")
                    PopKitText(stringResource(R.string.expense_edit_percentage))
                if (split != ExpenseSplit.Equal) {
                    val remaining =
                        if (split == ExpenseSplit.Exact) {
                            (total ?: 0L) - participants.sumOf { it.amount ?: 0L }
                        } else {
                            10_000L - participants.sumOf { it.basisPoints ?: 0L }
                        }
                    val remainingLabel =
                        if (split == ExpenseSplit.Exact) {
                            formatMoney(kotlin.math.abs(remaining), group.currency, locale)
                        } else {
                            BigDecimal.valueOf(kotlin.math.abs(remaining), 2)
                                .stripTrailingZeros()
                                .toPlainString() + "%"
                        }
                    PopKitText(
                        stringResource(
                            if (remaining < 0) R.string.expense_split_over
                            else R.string.expense_split_remaining,
                            remainingLabel,
                        ),
                        color =
                            if (remaining < 0 || (submitted && !validSplit))
                                PopKitTheme.colors.error
                            else PopKitTheme.colors.onSurfaceVariant,
                    )
                }
                PopKitText(
                    stringResource(R.string.expense_selected_count, participants.size),
                    style = PopKitTheme.typography.bodySmall,
                    color = PopKitTheme.colors.onSurfaceVariant,
                )
                val equalShares =
                    if (split == ExpenseSplit.Equal && total != null && participants.isNotEmpty()) {
                        participants.zip(splitAmounts(total, participants)).associate {
                            it.first.userId to it.second
                        }
                    } else emptyMap()
                members.forEachIndexed { index, member ->
                    val label = memberLabel(member.id, members)
                    val checked = member.id in selectedIds
                    Column(verticalArrangement = Arrangement.spacedBy(PopKitSpacing.extraSmall)) {
                        PopKitCheckbox(
                            checked,
                            { include ->
                                selectedIds =
                                    ArrayList(
                                        if (include) selectedIds + member.id
                                        else selectedIds - member.id
                                    )
                                onDraftChanged()
                            },
                            label =
                                equalShares[member.id]?.let {
                                    stringResource(
                                        R.string.ledger_member_amount,
                                        label,
                                        formatMoney(it, group.currency, locale),
                                    )
                                } ?: label,
                            enabled = enabled,
                            leadingContent = { MemberAvatar(member) },
                        )
                        if (checked && split == ExpenseSplit.Exact) {
                            PopKitTextField(
                                value = shareAmounts.getOrElse(index) { "" },
                                onValueChange = { value ->
                                    shareAmounts =
                                        ArrayList(
                                            members.indices.map {
                                                if (it == index) value
                                                else shareAmounts.getOrElse(it) { "" }
                                            }
                                        )
                                    onDraftChanged()
                                },
                                labelText = stringResource(R.string.expense_share_for, label),
                                keyboardOptions =
                                    KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.fillMaxWidth(),
                                enabled = enabled,
                            )
                        }
                        if (checked && split == ExpenseSplit.Percentage) {
                            PopKitTextField(
                                value = percentages.getOrElse(index) { "" },
                                onValueChange = { value ->
                                    percentages =
                                        ArrayList(
                                            members.indices.map {
                                                if (it == index) value
                                                else percentages.getOrElse(it) { "" }
                                            }
                                        )
                                    onDraftChanged()
                                },
                                labelText = stringResource(R.string.expense_percentage_for, label),
                                keyboardOptions =
                                    KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.fillMaxWidth(),
                                enabled = enabled,
                            )
                        }
                    }
                }
                if (submitted && participants.isEmpty()) {
                    PopKitText(
                        stringResource(R.string.expense_participants_error),
                        color = PopKitTheme.colors.error,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
        ExpenseReviewFooter(
            total = total,
            currency = group.currency,
            locale = locale,
            showError = submitted && !valid,
            enabled = enabled,
            onHeightChanged = onFooterHeightChanged,
            onReview = {
                focus.clearFocus()
                submitted = true
                confirm = valid
            },
        )
    }
    if (showDatePicker) {
        PopKitDatePickerDialog(
            selectedDateMillis = runCatching {
                    LocalDate.parse(date).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
                }
                    .getOrNull(),
            onConfirm = { millis ->
                val selectedDate =
                    Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate().toString()
                if (selectedDate != date) {
                    date = selectedDate
                    onDraftChanged()
                }
                showDatePicker = false
            },
            onDismissRequest = { showDatePicker = false },
            yearRange = 1..9999,
        )
    }
    if (confirm && valid) {
        val payload =
            ExpenseRequest(
                description.trim(),
                total,
                checkNotNull(payerId),
                split.value,
                participants,
                date,
                category.value,
                notes = notes,
                photos = photos,
                categoryDetail =
                    if (category == LedgerCategory.Other) categoryDetail.trim() else "",
            )
        PopKitModal(
            title = stringResource(R.string.expense_review),
            onDismissRequest = { confirm = false },
            actions = {
                LedgerButton(
                    R.string.expense_save,
                    {
                        confirm = false
                        onSave(payload)
                    },
                    enabled,
                    style = PopKitButtonStyle.Primary,
                    elevated = true,
                )
            },
        ) {
            PopKitText(payload.description, style = PopKitTheme.typography.titleMedium)
            PopKitText(formatMoney(total, group.currency, locale))
            MemberIdentity(
                checkNotNull(payerId),
                members,
                supportingText = stringResource(R.string.group_paid_by_label),
            )
            participants.zip(splitAmounts(total, participants)).forEach { (participant, share) ->
                MemberIdentity(
                    participant.userId,
                    members,
                    trailing = { PopKitText(formatMoney(share, group.currency, locale)) },
                )
            }
        }
    }
}

@Composable
private fun ExpenseReviewFooter(
    total: Long?,
    currency: String,
    locale: Locale,
    showError: Boolean,
    enabled: Boolean,
    onHeightChanged: (Int) -> Unit,
    onReview: () -> Unit,
) {
    Column(
        Modifier.fillMaxWidth()
            .background(PopKitTheme.colors.surfaceContainerLowest)
            .onSizeChanged { onHeightChanged(it.height) }
            .padding(PopKitSpacing.large),
        verticalArrangement = Arrangement.spacedBy(PopKitSpacing.small),
    ) {
        total?.let {
            PopKitText(
                stringResource(R.string.expense_total, formatMoney(it, currency, locale)),
                style = PopKitTheme.typography.titleMedium,
            )
        }
        if (showError) {
            PopKitText(
                stringResource(R.string.expense_check_fields),
                color = PopKitTheme.colors.error,
                style = PopKitTheme.typography.bodySmall,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
        }
        PopKitButton(
            stringResource(R.string.expense_review),
            onClick = onReview,
            enabled = enabled,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

private enum class ExpenseSplit(val value: String, val label: Int) {
    Equal("equal", R.string.expense_equal),
    Exact("exact", R.string.expense_exact),
    Percentage("percentage", R.string.expense_percentage),
}

internal fun splitAmounts(total: Long, participants: List<ExpenseParticipant>): List<Long> {
    if (participants.all { it.amount != null }) return participants.map { checkNotNull(it.amount) }
    val products = participants.map { total * (it.basisPoints ?: 0L) }
    if (participants.any { it.basisPoints != null }) {
        val shares = products.map { it / 10_000 }.toMutableList()
        val remaining = (total - shares.sum()).toInt()
        products.indices
            .sortedWith(
                compareByDescending<Int> { products[it] % 10_000 }
                    .thenBy { participants[it].userId }
            )
            .take(remaining)
            .forEach { shares[it]++ }
        return shares
    }
    val remainderIds =
        participants.map { it.userId }.sorted().take((total % participants.size).toInt()).toSet()
    return participants.map { total / participants.size + if (it.userId in remainderIds) 1 else 0 }
}

internal fun parseMinorUnits(input: String, currency: String, locale: Locale): Long? =
    parseDecimalUnits(
        input,
        Currency.getInstance(currency).defaultFractionDigits,
        locale,
        1_000_000_000_000L,
    )

private fun parseDecimalUnits(input: String, digits: Int, locale: Locale, max: Long): Long? {
    val decimal = DecimalFormatSymbols.getInstance(locale).decimalSeparator
    val normalized = input.trim().replace(decimal, '.')
    if (!normalized.matches(Regex("[0-9]+(\\.[0-9]+)?"))) return null
    return runCatching { normalized.toBigDecimal().movePointRight(digits).longValueExact() }
        .getOrNull()
        ?.takeIf { it in 0..max }
}

private fun amountInput(amount: Long, currency: String): String =
    BigDecimal.valueOf(amount, Currency.getInstance(currency).defaultFractionDigits).toPlainString()

@Composable
internal fun LedgerField(
    label: Int,
    value: String,
    onChange: (String) -> Unit,
    enabled: Boolean,
    keyboard: KeyboardType = KeyboardType.Text,
) {
    PopKitTextField(
        value,
        onChange,
        modifier = Modifier.fillMaxWidth(),
        enabled = enabled,
        labelText = stringResource(label),
        keyboardOptions = KeyboardOptions(keyboardType = keyboard),
    )
}

@Composable
internal fun LedgerButton(
    label: Int,
    onClick: () -> Unit,
    enabled: Boolean = true,
    style: PopKitButtonStyle = PopKitButtonStyle.Text,
    elevated: Boolean = false,
    color: PopKitButtonColor =
        if (style == PopKitButtonStyle.Primary) PopKitButtonColor.Secondary
        else PopKitButtonColor.Neutral,
) {
    PopKitButton(
        stringResource(label),
        onClick,
        enabled = enabled,
        style = style,
        elevated = elevated,
        color = color,
    )
}

@Composable
internal fun memberLabel(id: Long, members: List<LedgerMember>): String =
    userLabel(id, members.firstOrNull { it.id == id }?.name)
