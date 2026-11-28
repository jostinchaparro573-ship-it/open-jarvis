package com.openjarvis.agent

import android.content.Context
import com.openjarvis.accessibility.JarvisAccessibilityService

/**
 * Executes only locally verifiable, low-risk actions.
 *
 * Screen taps and text entry are deliberately disabled here as well as in
 * AgentCore: this executor must not become a confirmation bypass. It also
 * does not send screen contents or failed-action context to a cloud model.
 */
class SelfHealingExecutor(@Suppress("UNUSED_PARAMETER") appContext: Context) {

    suspend fun executeWithHealing(
        action: Action,
        executionContext: ExecutionContext,
        attempt: Int = 1
    ): ActionResult {
        // Keep the legacy parameters for source compatibility with callers.
        @Suppress("UNUSED_VARIABLE")
        val compatibilityArgs = executionContext.phaseId to attempt

        return when (action.action) {
            Action.OPEN_APP, Action.PRESS_BACK -> tryExecuteAction(action)
            Action.TAP, Action.TYPE -> ActionResult.Failed(
                "Screen interaction is disabled until explicit per-action confirmation is implemented"
            )
            else -> ActionResult.Failed(
                "Action is not supported by the safe self-healing executor"
            )
        }
    }

    private fun tryExecuteAction(action: Action): ActionResult {
        val service = JarvisAccessibilityService.instance
            ?: return ActionResult.Failed("Accessibility service is not enabled")

        return try {
            when (action.action) {
                Action.OPEN_APP -> {
                    val packageName = action.packageName
                        ?: return ActionResult.Failed("Missing application package")
                    val launched = service.openAppByPackage(packageName)
                    if (launched) ActionResult.Success("Application launch requested")
                    else ActionResult.Failed("Application could not be opened")
                }
                Action.PRESS_BACK -> {
                    if (service.pressBack()) ActionResult.Success("Pressed back")
                    else ActionResult.Failed("Back action was not accepted")
                }
                else -> ActionResult.Failed("Action is not supported by the verified executor")
            }
        } catch (error: Exception) {
            ActionResult.Failed(error.message ?: "Action failed")
        }
    }

    data class ExecutionContext(
        val expectedState: String?,
        val phaseId: String,
        val previousPhaseOutcome: String?,
        val screenBefore: String
    )

    sealed class ActionResult {
        data class Success(val message: String) : ActionResult()
        data class Failed(val reason: String) : ActionResult()
    }
}
