package tv.cleanyour.core.flows

import kotlinx.coroutines.test.runTest
import tv.cleanyour.core.engine.JournalRecord
import tv.cleanyour.core.engine.PauseReason
import tv.cleanyour.core.engine.RunState
import tv.cleanyour.core.model.BlobRef
import tv.cleanyour.core.model.FileRoute
import tv.cleanyour.core.model.Op
import tv.cleanyour.core.model.PlanId
import tv.cleanyour.core.model.RemoteDir
import tv.cleanyour.core.model.RemotePath
import tv.cleanyour.core.planner.PlanKind
import tv.cleanyour.testing.fixtures.MemoryDocumentStore
import tv.cleanyour.testing.fixtures.MemoryJournal
import tv.cleanyour.testing.fixtures.Samples
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

// This fork (phase 2): the look card's own words for where a THEME run stopped and what the TV
// answered (RunLines.lookStop), so the cause is on the card without a report. The step is the
// step's narration with the op's stable word; the answer is the journal's stderr head, cleaned.
class RunLinesLookStopTest {
    private val planId = PlanId("01FAKEPLAN0000000000000001")
    private val config = RemotePath(RemoteDir.OVERLAY, listOf("config.json"))
    private val blob = BlobRef(Samples.zeroHash, 12, "blobs/" + Samples.zeroHash.hex)
    private val push = Op.PushAsset(blob, config, Samples.zeroHash, FileRoute.THEME_PROVIDER)

    private fun plan() = Samples.plan(
        listOf(Op.Mkdir(RemoteDir.TMP), push, Op.RestartHome(tv.cleanyour.core.model.Component(tv.cleanyour.core.model.PackageName("com.uutkarssh.tvhome"), ".MainActivity"))),
        kind = PlanKind.THEME, id = planId,
    )

    private suspend fun ledger(vararg records: JournalRecord): RunLedger {
        val journal = MemoryJournal()
        journal.append(JournalRecord.PlanStart(planId, Samples.miTvId(), Samples.zeroHash, 3, Samples.zeroHash, "0.5.0", 0))
        for (r in records) journal.append(r)
        return RunLedger(MemoryDocumentStore(), journal)
    }

    @Test fun theFailedStepAndTheTvsAnswer() = runTest {
        val p = RunState.Paused(plan(), at = 1, reason = PauseReason.STEP_FAILED, error = tv.cleanyour.core.model.AdbError.NonZeroExit(1, ""))
        val l = ledger(
            JournalRecord.Begin(planId, 0, Op.Mkdir(RemoteDir.TMP), listOf("mkdir"), null, 0),
            JournalRecord.Done(planId, 0, 0, true, 1),
            JournalRecord.Begin(planId, 1, push, listOf("write"), null, 2),
            JournalRecord.Failed(planId, 1, 1, "exit 1", "provider: Error while accessing provider: java.io.FileNotFoundException; copy: cp: /sdcard/Android/data/com.uutkarssh.tvhome/files/config.json: Read-only file system"),
            JournalRecord.Paused(planId, 1, PauseReason.STEP_FAILED),
        )
        val stop = assertNotNull(RunLines.lookStop(p, l))
        assertEquals("step 1 (PushAsset config.json via provider)", stop.step)
        assertEquals("provider: Error while accessing provider: java.io.FileNotFoundException; copy: cp: /sdcard/Android/data/com.uutkarssh.tvhome/files/config.json: Read-only file system", stop.answer)
    }

    @Test fun aVerifyMismatchNamesTheExpectedAndTheGot() = runTest {
        val p = RunState.Paused(plan(), at = 1, reason = PauseReason.STEP_FAILED, error = tv.cleanyour.core.model.AdbError.Policy.GuardFailed(-1, "expected x, got y"))
        val l = ledger(
            JournalRecord.Begin(planId, 1, push, listOf("write"), null, 2),
            JournalRecord.Failed(planId, 1, null, "verify: expected <sha>, got e3b0c44...", ""),
            JournalRecord.Paused(planId, 1, PauseReason.STEP_FAILED),
        )
        val stop = assertNotNull(RunLines.lookStop(p, l))
        assertEquals("step 1 (PushAsset config.json via provider)", stop.step)
        assertEquals("verify: expected <sha>, got e3b0c44...", stop.answer)
    }

    @Test fun noJournalRecordNoStop() = runTest {
        val p = RunState.Paused(plan(), at = 1, reason = PauseReason.STEP_FAILED, error = tv.cleanyour.core.model.AdbError.Transport.Closed)
        assertNull(RunLines.lookStop(p, ledger()))
    }

    @Test fun aPauseThatIsNotAStepFailureHasNoStop() = runTest {
        val p = RunState.Paused(plan(), at = 0, reason = PauseReason.STALE, error = null)
        assertNull(RunLines.lookStop(p, ledger()))
        val lost = RunState.Paused(plan(), at = 1, reason = PauseReason.CONNECTION_LOST, error = tv.cleanyour.core.model.AdbError.Transport.Closed)
        assertNull(RunLines.lookStop(lost, ledger()))
    }

    @Test fun theCopyLineIsThePauseLine() = runTest {
        val p = RunState.Paused(plan(), at = 1, reason = PauseReason.STEP_FAILED, error = tv.cleanyour.core.model.AdbError.NonZeroExit(1, ""))
        val l = ledger(
            JournalRecord.Begin(planId, 1, push, listOf("write"), null, 2),
            JournalRecord.Failed(planId, 1, 1, "exit 1", "provider: no exception named; copy: no answer"),
            JournalRecord.Paused(planId, 1, PauseReason.STEP_FAILED),
        )
        assertEquals(
            "paused STEP_FAILED at step 1: step failed: PushAsset config.json via provider: nonzero_exit(1) provider: no exception named; copy: no answer",
            RunLines.pause(p, l),
        )
    }
}
