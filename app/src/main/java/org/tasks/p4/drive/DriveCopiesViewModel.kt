package org.tasks.p4.drive

import android.accounts.AuthenticatorException
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.api.services.drive.DriveScopes
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.tasks.R
import org.tasks.backup.TasksJsonImporter
import org.tasks.gtasks.GoogleAccountPicker
import org.tasks.gtasks.accountErrorMessage
import java.io.IOException
import javax.inject.Inject

@HiltViewModel
class DriveCopiesViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val copies: DriveCopies,
    private val accountPicker: GoogleAccountPicker,
) : ViewModel() {

    /** The list of the copies that can be restored. */
    sealed interface CopyList {
        data object Loading : CopyList
        data class Failed(val message: String) : CopyList
        data class Loaded(val copies: List<RemoteCopy>) : CopyList
    }

    val state = copies.state

    var connecting by mutableStateOf(false)
        private set

    /** Null while the settings are displayed. */
    var list by mutableStateOf<CopyList?>(null)
        private set
    var restoring by mutableStateOf(false)
        private set
    var restored by mutableStateOf<TasksJsonImporter.ImportResult?>(null)

    private val messageChannel = Channel<String>(Channel.BUFFERED)
    val messages = messageChannel.receiveAsFlow()
    private var job: Job? = null

    fun formatTime(time: Long) = copies.formatTime(time)

    fun lastCopy(last: Long) = copies.lastCopy(last)

    fun connect(account: String? = null) {
        if (job?.isActive == true) return
        job = viewModelScope.launch {
            try {
                val name = accountPicker.pick(
                    loginHint = account,
                    scope = DriveScopes.DRIVE_FILE,
                    onAccountChosen = { connecting = true },
                )
                copies.connect(name)
                messageChannel.send(context.getString(R.string.p4_drive_connected))
            } catch (e: CancellationException) {
                // The picker throws it both when the user refuses and when this screen is closed.
                messageChannel.trySend(context.getString(R.string.p4_drive_access_refused))
                throw e
            } catch (e: AuthenticatorException) {
                messageChannel.send(context.getString(R.string.p4_drive_error_not_registered))
            } catch (e: IOException) {
                messageChannel.send(context.getString(R.string.p4_drive_error_network))
            } catch (e: Exception) {
                messageChannel.send(
                    context.accountErrorMessage(e) ?: context.getString(R.string.p4_drive_error_other)
                )
            } finally {
                connecting = false
            }
        }
    }

    fun disconnect() = copies.disconnect()

    fun copyNow() {
        if (state.value.percent != null || state.value.account == null) return
        viewModelScope.launch {
            // Leaving the screen does not interrupt the copy.
            val problem = withContext(NonCancellable) { copies.copyNow() }
            messageChannel.trySend(
                context.getString(problem?.let(DriveCopies::message) ?: R.string.p4_drive_done)
            )
        }
    }

    fun setAutomatic(automatic: Boolean) = copies.setAutomatic(automatic)

    fun setDays(days: Int) = copies.setDays(days)

    fun setReport(report: Boolean) = copies.setReport(report)

    fun showList() {
        list = CopyList.Loading
        viewModelScope.launch {
            val result = try {
                CopyList.Loaded(copies.list())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                CopyList.Failed(context.getString(DriveCopies.message(copies.problem(e))))
            }
            if (list != null) list = result
        }
    }

    fun hideList() {
        list = null
    }

    fun restore(copy: RemoteCopy) {
        if (restoring) return
        restoring = true
        viewModelScope.launch {
            try {
                restored = withContext(NonCancellable) { copies.restore(copy) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val problem = copies.problem(e)
                messageChannel.send(
                    context.getString(
                        if (problem == DriveProblem.OTHER) R.string.p4_drive_restore_failed
                        else DriveCopies.message(problem)
                    )
                )
            } finally {
                restoring = false
            }
        }
    }
}
