package com.projetofio.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.projetofio.app.application.ExportFormat
import com.projetofio.app.application.FioService
import com.projetofio.app.application.ReturnsService
import com.projetofio.app.domain.AppLockMode
import com.projetofio.app.domain.AppSettings
import com.projetofio.app.domain.Entry
import com.projetofio.app.domain.PendingReturn
import com.projetofio.app.domain.ReturnConsentState
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FioUiState(
    val draftText: String = "",
    val entries: List<Entry> = emptyList(),
    val deletedEntries: List<Entry> = emptyList(),
    val settings: AppSettings = AppSettings(),
    val pendingReturnId: String? = null,
    val openedReturn: PendingReturn? = null,
    val loading: Boolean = true,
    val saving: Boolean = false,
    val returnActionInProgress: Boolean = false,
    val savedNotice: Boolean = false,
    val recoverableError: String? = null,
    val archiveError: Boolean = false,
)

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class FioViewModel(
    private val service: FioService,
    private val returnsService: ReturnsService? = null,
) : ViewModel() {
    private val mutableState = MutableStateFlow(FioUiState())
    val state: StateFlow<FioUiState> = mutableState.asStateFlow()
    private val draftChanges = MutableStateFlow("")
    private val saveInProgress = AtomicBoolean(false)

    init {
        viewModelScope.launch {
            runCatching {
                service.purgeExpired()
                val draft = service.loadDraft()
                val settings = service.loadSettings()
                val text = draft?.content.orEmpty()
                draftChanges.value = text
                val pending = returnsService?.loadPendingReturn()
                mutableState.update {
                    it.copy(
                        draftText = text,
                        settings = settings,
                        pendingReturnId = pending?.returnRecord?.id,
                        loading = false,
                    )
                }
            }.onFailure(::showDataFailure)
        }
        viewModelScope.launch {
            service.observeActiveEntries()
                .catch { showDataFailure(it, archive = true) }
                .collect { entries -> mutableState.update { it.copy(entries = entries, archiveError = false) } }
        }
        viewModelScope.launch {
            service.observeDeletedEntries()
                .catch { showDataFailure(it, archive = true) }
                .collect { entries -> mutableState.update { it.copy(deletedEntries = entries) } }
        }
        viewModelScope.launch {
            draftChanges.drop(1).debounce(700).distinctUntilChanged().collect { content ->
                runCatching { service.autosaveDraft(content) }
                    .onFailure { showDataFailure(it) }
            }
        }
    }

    fun onDraftChanged(content: String) {
        mutableState.update { it.copy(draftText = content, savedNotice = false, recoverableError = null) }
        draftChanges.value = content
    }

    fun saveEntry() {
        val content = state.value.draftText
        if (content.isBlank() || !saveInProgress.compareAndSet(false, true)) return
        mutableState.update { it.copy(saving = true, savedNotice = false, recoverableError = null) }
        viewModelScope.launch {
            try {
                service.saveEntry(content)
                draftChanges.value = ""
                mutableState.update { it.copy(draftText = "", saving = false, savedNotice = true) }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                mutableState.update {
                    it.copy(
                        saving = false,
                        savedNotice = false,
                        recoverableError = "Não foi possível guardar agora. O texto continua no editor; tente novamente antes de fechar o Fio.",
                    )
                }
            } finally {
                saveInProgress.set(false)
            }
        }
    }

    fun editEntry(id: String, content: String) = launchAction { service.editEntry(id, content) }

    fun deleteEntry(id: String) = launchAction { service.moveToRecentlyDeleted(id) }

    fun recoverEntry(id: String) = launchAction { service.recoverEntry(id) }

    fun permanentlyDelete(id: String) = launchAction { service.permanentlyDelete(id) }

    fun setAppLockMode(mode: AppLockMode) = launchAction {
        service.setAppLockMode(mode)
        mutableState.update { it.copy(settings = service.loadSettings()) }
    }

    fun enableReturns() = launchReturnAction {
        returnsService?.enableReturns() ?: error("Returns are not configured")
        mutableState.update { it.copy(settings = service.loadSettings()) }
        refreshPendingReturn()
    }

    fun pauseReturns() = launchReturnAction {
        returnsService?.pauseReturns() ?: error("Returns are not configured")
        mutableState.update { it.copy(settings = service.loadSettings(), pendingReturnId = null) }
    }

    fun resumeReturns() = launchReturnAction {
        returnsService?.resumeReturns() ?: error("Returns are not configured")
        mutableState.update { it.copy(settings = service.loadSettings()) }
        refreshPendingReturn()
    }

    fun openPendingReturn() = openReturn(null)

    fun openNotificationReturn(id: String) = openReturn(id)

    fun dismissOpenedReturn() {
        val opened = state.value.openedReturn ?: return
        viewModelScope.launch {
            runCatching {
                returnsService?.dismissReturn(opened.returnRecord.id)
                mutableState.update { it.copy(openedReturn = null) }
                refreshPendingReturn()
            }.onFailure(::showDataFailure)
        }
    }

    fun neverReturnOpenedEntry() {
        val opened = state.value.openedReturn ?: return
        viewModelScope.launch {
            runCatching {
                returnsService?.dismissReturn(opened.returnRecord.id)
                returnsService?.neverReturn(opened.entry.id)
                mutableState.update { it.copy(openedReturn = null) }
                refreshPendingReturn()
            }.onFailure(::showDataFailure)
        }
    }

    suspend fun buildExport(format: ExportFormat): String = service.export(format)

    private fun openReturn(id: String?) {
        viewModelScope.launch {
            mutableState.update { it.copy(returnActionInProgress = true, recoverableError = null) }
            runCatching { returnsService?.openReturn(id) }
                .onSuccess { opened ->
                    if (opened == null) {
                        mutableState.update {
                            it.copy(
                                returnActionInProgress = false,
                                pendingReturnId = null,
                                recoverableError = "Esta devolução não está mais disponível.",
                            )
                        }
                    } else {
                        mutableState.update {
                            it.copy(
                                returnActionInProgress = false,
                                pendingReturnId = null,
                                openedReturn = opened,
                            )
                        }
                    }
                }
                .onFailure(::showDataFailure)
        }
    }

    private suspend fun refreshPendingReturn() {
        val pending = returnsService?.loadPendingReturn()
        mutableState.update { it.copy(pendingReturnId = pending?.returnRecord?.id) }
    }

    private fun launchAction(action: suspend () -> Unit) {
        viewModelScope.launch { runCatching { action() }.onFailure(::showDataFailure) }
    }

    private fun launchReturnAction(action: suspend () -> Unit) {
        viewModelScope.launch {
            mutableState.update { it.copy(returnActionInProgress = true, recoverableError = null) }
            runCatching { action() }
                .onSuccess { mutableState.update { it.copy(returnActionInProgress = false) } }
                .onFailure { error ->
                    mutableState.update { it.copy(returnActionInProgress = false) }
                    showDataFailure(error)
                }
        }
    }

    private fun showDataFailure(error: Throwable, archive: Boolean = false) {
        if (error is CancellationException) throw error
        mutableState.update {
            it.copy(
                loading = false,
                archiveError = it.archiveError || archive,
                recoverableError = "Os dados locais não puderam ser abertos com segurança. Nada foi apagado.",
            )
        }
    }

    class Factory(
        private val service: FioService,
        private val returnsService: ReturnsService? = null,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(FioViewModel::class.java))
            return FioViewModel(service, returnsService) as T
        }
    }
}
