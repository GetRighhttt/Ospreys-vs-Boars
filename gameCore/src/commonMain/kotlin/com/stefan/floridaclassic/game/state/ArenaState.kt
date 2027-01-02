package com.stefan.floridaclassic.game.state

import com.stefan.floridaclassic.game.model.ActiveRunnerMove
import com.stefan.floridaclassic.game.model.DriveDifficulty
import com.stefan.floridaclassic.game.model.FieldVector
import com.stefan.floridaclassic.game.model.FieldSize
import com.stefan.floridaclassic.game.model.RunStatus
import com.stefan.floridaclassic.game.model.PracticeLesson
import com.stefan.floridaclassic.game.model.Player
import com.stefan.floridaclassic.game.model.RunnerMove
import com.stefan.floridaclassic.game.physics.chasing
import com.stefan.floridaclassic.game.physics.firstContactFraction
import com.stefan.floridaclassic.game.physics.movedBy
import com.stefan.floridaclassic.game.physics.touches
import kotlin.math.ceil
import kotlin.random.Random

/**
 * Owns the runner, defenders, and measured field bounds for one arena composition.
 *
 * Resize creates the initial players or constrains existing positions. A frame
 * moves the runner and advances the defense.
 * World coordinates drive movement and contact. The camera carries the runner
 * forward while input steers within the viewport. Contact or reaching the far
 * end zone ends the run; restart restores positions and camera progress.
 * All football players reuse the Player geometry model. All coordinates and
 * speeds passed here use pixels; App performs density conversion.
 *
 * @author Stefan Bayne
 * @since 2026-11-27
 */
class ArenaState(
    private val playerRadius: Float,
    fieldScreens: Float = 3f,
    extraEndZoneYards: Float = 0f,
    private val defenderStartYards: Float = 0f,
    private val defendersPerWave: Int = 1,
    private val yardsBetweenWaves: Int = 15,
    private val singleDefenderSidelines: Boolean = false,
    private val startingDefenders: Int = defendersPerWave,
    private val redZoneDifficulty: DriveDifficulty? = null,
    private val followRunner: Boolean = false,
    private val knockbackFieldScreens: Float = fieldScreens,
    val defendersAreObstacles: Boolean = false,
    private val defenderCutSpeedRatio: Float = 0.36f,
    private val random: Random = Random.Default,
    private val practice: PracticeLesson? = null,
) {
    init {
        require(defendersPerWave in 1..2)
        require(startingDefenders in 1..5)
        require(yardsBetweenWaves in 1..100)
        require(defenderCutSpeedRatio.isFinite() && defenderCutSpeedRatio >= 0f)
    }

    private val redZoneChallenge = redZoneDifficulty != null
    private val redZoneStartingYards = redZoneDifficulty?.let { DriveDifficulty.RED_ZONE_STARTING_YARDS.toFloat() }
    private var defenseHasStarted = !redZoneChallenge && defenderStartYards == 0f
    private var redZoneSnapDelayRemaining = RED_ZONE_SNAP_DELAY_SECONDS
    private val moves = RunnerMoves()
    private val knockbacks = DefenderKnockbacks()
    private val defenderRushes = mutableListOf<DefenderRush>()
    private var rushWaveOrder = emptyList<List<Float>>()
    private var nextRedZoneWave = 1

    private var practicedJuke = false
    private var practicedSpinContact = false
    private var practicedChain = false

    /** Checks the action and the distance covered, so tapping in place cannot pass a lesson. */
    val practiceComplete: Boolean
        get() {
            val progress = player?.position?.y ?: return false
            return when (practice) {
                PracticeLesson.Steer -> status == RunStatus.Running && progress <= size.height * 0.62f
                PracticeLesson.Juke -> status == RunStatus.Running && practicedJuke && progress <= size.height * 0.38f
                PracticeLesson.Spin -> status == RunStatus.Running && practicedSpinContact && progress <= size.height * 0.38f
                PracticeLesson.Chain -> status == RunStatus.Running && practicedChain && progress <= size.height * 0.30f
                PracticeLesson.Score -> status == RunStatus.Touchdown
                null -> false
            }
        }

    val activeMove: ActiveRunnerMove? get() = if (isRunning) moves.active else null
    val knockedBackDefenderIndices: Set<Int> get() = knockbacks.indices

    fun knockbackProgress(index: Int): Float? = knockbacks.progress(index)
    fun knockbackSpinDirection(index: Int): Float = knockbacks.spinDirection(index)

    var runnerFacing = upfield
        private set

    fun tryMove(move: RunnerMove, steering: FieldVector = FieldVector.Zero): Boolean {
        val facing = steering.unitDirectionOrNull() ?: runnerFacing
        if (!isRunning || !moves.tryStart(move, facing)) return false
        runnerFacing = facing
        if (redZoneChallenge) defenseHasStarted = true
        return true
    }

    fun clearPendingMove() = moves.clearPending()

    private fun FieldVector.unitDirectionOrNull(): FieldVector? {
        val length = getDistance()
        return if (length > 0f && length.isFinite()) this / length else null
    }

    val camera = FieldCamera(
        fieldScreens, extraEndZoneYards,
        startingYardsToGoal = redZoneStartingYards,
    )
    var player: Player? = null
        private set
    var defenders: List<Player> = emptyList()
        private set
    var size = FieldSize.Zero
        private set

    var status = RunStatus.Running
        private set

    val redZoneReady: Boolean
        get() = redZoneChallenge && !defenseHasStarted && isRunning

    val secondsUntilRedZoneSnap: Double?
        get() = redZoneSnapDelayRemaining.takeIf { redZoneReady }

    val yardsRemaining: Float
        get() = if (redZoneStartingYards != null && (player == null || redZoneReady)) {
            redZoneStartingYards
        } else player?.let { camera.yardsToGoal(it.position.y - it.radiusIn(size)) } ?: 100f

    private var fewestYardsRemaining = 100f
    val farthestYardsGained: Int
        get() = 100 - ceil(fewestYardsRemaining).toInt()

    val isRunning: Boolean
        get() = isReady && status == RunStatus.Running

    val isReady: Boolean
        get() = player != null && (practice != null || defenders.isNotEmpty()) && size.width > 0f && size.height > 0f

    /**
     * A resize changes the camera offset as well as the visible bounds.
     * Shift existing world positions by that offset change to keep their screen y
     * positions steady. On the first measurement, use the starting formation.
     */
    fun resize(bounds: FieldSize) {
        if (bounds.width <= 0f || bounds.height <= 0f) {
            size = bounds
            return
        }
        val oldOffset = camera.offsetY
        val placeFormation = player == null || redZoneReady
        camera.resize(bounds)
        if (placeFormation) camera.reset()
        size = bounds
        val offsetChange = FieldVector(0f, camera.offsetY - oldOffset)
        player = if (placeFormation) startingRunner().withinViewport()
        else player?.let { it.copy(position = it.position + offsetChange).withinViewport() }
        defenders = if (placeFormation) {
            startingDefense().also { formation ->
                defenderRushes.clear()
                if (defendersAreObstacles) defenderRushes.addAll(formation.map { DefenderRush(it.position.x) })
            }
        } else {
            defenders.map { it.copy(position = it.position + offsetChange).constrainedTo(camera.fieldSize) }
        }
        checkForOutcome()
    }

    private fun startingRunner(): Player {
        val centerY = if (practice != null) {
            size.height * 0.80f
        } else if (redZoneStartingYards != null) {
            val radius = playerRadius.coerceAtMost(size.minDimension / 2f)
            camera.worldYAtYardsToGoal(redZoneStartingYards) + radius
        } else {
            camera.fieldSize.height - minOf(camera.endZoneHeight / 2f, size.height * 0.07f)
        }
        return Player(FieldVector(size.width / 2f, centerY), playerRadius)
    }

    private fun startingDefense(): List<Player> {
        fun defender(lane: Float, worldY: Float): Player =
            Player(FieldVector(size.width * lane, worldY), playerRadius).constrainedTo(camera.fieldSize)

        if (practice != null) {
            return when (practice) {
                PracticeLesson.Juke, PracticeLesson.Spin -> listOf(defender(0.5f, size.height * 0.50f))
                PracticeLesson.Chain -> listOf(
                    defender(0.5f, size.height * 0.56f),
                    defender(0.24f, size.height * 0.40f),
                    defender(0.76f, size.height * 0.40f),
                )
                else -> emptyList()
            }
        }
        return if (redZoneDifficulty != null) {
            redZoneWave(0, camera.worldYAtYardsToGoal(RED_ZONE_FIRST_WAVE_YARDS))
        } else {
            val front = camera.offsetY + size.height * 0.15f
            val deep = camera.offsetY + size.height * 0.06f
            when (startingDefenders) {
                1 -> listOf(defender(0.5f, front))
                2 -> listOf(defender(0.22f, front), defender(0.78f, front))
                3 -> listOf(defender(0.22f, front), defender(0.78f, front), defender(0.5f, deep))
                4 -> if (defendersAreObstacles) {
                    // Keep one middle lane in the opening rush. Vary which two arrive first.
                    val lanes = (openingSideLanes.shuffled(random).take(3) + 0.5f).shuffled(random)
                    lanes.mapIndexed { index, lane -> defender(lane, if (index < 2) front else deep) }
                } else listOf(
                    defender(0.22f, front), defender(0.78f, front),
                    defender(0.35f, deep), defender(0.65f, deep),
                )
                else -> listOf(
                    defender(0.22f, front), defender(0.78f, front),
                    defender(0.35f, deep), defender(0.65f, deep), defender(0.5f, camera.offsetY),
                )
            }
        }
    }

    /**
     * Convert to screen coordinates before applying the visible boundary rules.
     * Convert back afterward because movement and collision checks use world positions.
     * The returned copy prevents the runner from steering into the hidden field.
     */
    private fun Player.withinViewport(): Player {
        val visible = copy(position = camera.worldToScreen(position)).constrainedTo(size)
        return visible.copy(position = camera.screenToWorld(visible.position))
    }

    /** Places the runner in world coordinates for checkpoints and simulation tests. */
    fun movePlayerTo(position: FieldVector) {
        if (!isRunning) return
        val runner = player?.copy(position = position)?.withinViewport() ?: return
        player = runner
        updateDefenseStart(runner)
        recordProgress()
        checkForOutcome()
        if (isRunning) addDefendersForProgress()
        checkForOutcome()
    }

    /**
     * Recreate the runner and initial defender after returning the camera to the near end.
     * App clears held input before calling this method, so the new run starts with no held steering.
     */
    fun restart() {
        defenseHasStarted = !redZoneChallenge && defenderStartYards == 0f
        redZoneSnapDelayRemaining = RED_ZONE_SNAP_DELAY_SECONDS
        rushWaveOrder = emptyList()
        nextRedZoneWave = 1
        runnerFacing = upfield
        moves.reset()
        practicedJuke = false
        practicedSpinContact = false
        practicedChain = false
        knockbacks.clear()
        camera.reset()
        player = null
        defenders = emptyList()
        fewestYardsRemaining = 100f
        status = RunStatus.Running
        resize(size)
    }

    /**
     * Updates one frame using seconds and speeds in pixels per second.
     * A direction of length one requests full speed. Zero means no steering.
     *
     * First advance the camera, then subtract its actual travel from the runner's
     * world y. That keeps an idle runner at the same screen y as the field scrolls.
     * Steering adds direction * runnerSpeed * elapsedSeconds to that world position.
     * In obstacle drives, defenders rush downfield after they come into view and cut toward the runner as they approach.
     *
     * Check contact between movement steps so either player's move can end the run.
     * Returns the seconds spent in play. The Redzone countdown uses only the part of the
     * frame before the snap, so the rest of that frame still goes to live play.
     */
    fun update(
        direction: FieldVector,
        runnerSpeed: Float,
        defenderSpeed: Float,
        elapsedSeconds: Float,
        scrollSpeed: Float = 0f,
    ): Double {
        if (!isRunning || !elapsedSeconds.isFinite()) return 0.0
        var remaining = elapsedSeconds.coerceAtLeast(0f).toDouble()
        val steering = if (moves.isActive) null else direction.unitDirectionOrNull()
        if (redZoneReady) {
            if (steering == null) {
                val wait = minOf(remaining, redZoneSnapDelayRemaining)
                remaining -= wait
                redZoneSnapDelayRemaining -= wait
                if (redZoneSnapDelayRemaining > 0.0) return 0.0
            }
            defenseHasStarted = true
        }
        // Treat steering as intent so standing still or scrolling never turns the runner.
        steering?.let { runnerFacing = it }
        val availablePlayTime = remaining
        do {
            val strike = moves.strike
            val contactStep = if (defendersAreObstacles || strike != null || knockbacks.hasPushes) {
                1.0 / 120.0
            } else Double.POSITIVE_INFINITY
            val step = minOf(remaining, moves.untilBoundary(), contactStep)
            advanceFrame(direction, runnerSpeed, defenderSpeed, step, scrollSpeed, strike)
            if (isRunning) {
                val facing = direction.unitDirectionOrNull() ?: runnerFacing
                moves.advance(step, facing)
                if (practice != null) {
                    practicedJuke = practicedJuke || (strike != null && strike != RunnerMove.Spin)
                    practicedChain = practicedChain || moves.chainedSpin
                }
            } else {
                moves.clearPending()
            }
            remaining -= step
        } while (remaining > 0.0 && isRunning)
        return availablePlayTime - remaining
    }

    private fun advanceFrame(
        direction: FieldVector,
        runnerSpeed: Float,
        defenderSpeed: Float,
        step: Double,
        scrollSpeed: Float,
        strike: RunnerMove?,
    ) {
        val specialContact = strike != null || knockbacks.hasPushes
        if (!specialContact) checkForOutcome()
        if (!isRunning) return

        val runner = player ?: return
        val seconds = step.toFloat()
        val cameraTravel = camera.advance(scrollSpeed, seconds)
        val carriedRunner = runner.copy(position = runner.position - FieldVector(0f, cameraTravel))
        val displacement = moves.displacement(direction, runnerSpeed, step, playerRadius / 18f)
        val candidate = carriedRunner.copy(position = carriedRunner.position + displacement)
            .constrainedTo(camera.fieldSize)
        if (followRunner && displacement.y < 0f) {
            camera.follow(candidate.position.y - candidate.radiusIn(size))
        }
        val destination = candidate.withinViewport()

        if (specialContact || defendersAreObstacles) {
            advanceSweptContacts(destination, defenderSpeed, seconds, strike)
            if (isRunning) addDefendersForProgress()
        } else {
            player = destination
            recordProgress()
            // Ordinary steering keeps the runner-first contact rule.
            checkForOutcome()
            if (!isRunning) return
            addDefendersForProgress()
            val pursuitTime = defenseActiveSeconds(runner, destination, seconds)
            updateDefenseStart(destination)
            defenders = defenders.map { it.chasing(destination.position, defenderSpeed, pursuitTime, camera.fieldSize) }
            checkForOutcome()
        }
    }

    /** Give defenders only the part of the frame after the runner crosses the line. */
    private fun defenseActiveSeconds(start: Player, end: Player, seconds: Float): Float {
        if (defenseHasStarted) return seconds
        val line = camera.worldYAtYardsToGoal(100f - defenderStartYards)
        val endEdge = end.position.y - end.radiusIn(size)
        if (endEdge >= line) return 0f
        val startEdge = start.position.y - start.radiusIn(size)
        if (startEdge <= line) return seconds
        return seconds * (line - endEdge) / (startEdge - endEdge)
    }

    private fun updateDefenseStart(runner: Player) {
        if (!defenseHasStarted) {
            val line = camera.worldYAtYardsToGoal(100f - defenderStartYards)
            defenseHasStarted = runner.position.y - runner.radiusIn(size) < line
        }
    }

    /**
     * Sweep the runner and defenders across the same time interval, stop at
     * the first impact, and rebuild the remaining paths from that position.
     * A defender can tackle before a rebound gets there. At an exact tie the
     * rebound applies first, so the struck defender starts to stumble.
     */
    private fun advanceSweptContacts(destination: Player, speed: Float, seconds: Float, strike: RunnerMove?) {
        var remaining = seconds
        while (remaining > 0f && isRunning) {
            val runner = player ?: return
            val step = minOf(remaining, knockbacks.untilBoundary())
            val runnerMovement = destination.position - runner.position
            val runnerEnd = runner.copy(position = runner.position + runnerMovement * (step / remaining))
            val before = defenders
            val field = camera.fieldSize
            val activeSeconds = defenseActiveSeconds(runner, runnerEnd, step)
            val after = before.mapIndexed { index, defender ->
                knockbacks.move(index, defender, step, field)
                    ?: if (defendersAreObstacles) {
                        rushDownfield(defender, defenderRushes[index], runnerEnd, speed, activeSeconds)
                    } else {
                        defender.chasing(runnerEnd.position, speed, activeSeconds, field)
                    }
            }
            val transfer = if (knockbacks.hasPushes) knockbacks.firstTransfer(before, after, size) else null
            val contact = firstContact(
                runnerEnd, swept = true, strike = strike,
                previousRunner = runner, previousDefenders = before, currentDefenders = after,
            )
            val transferFirst = transfer != null && (contact == null || transfer.fraction <= contact.fraction)
            val fraction = if (transferFirst) transfer.fraction else contact?.fraction ?: 1f
            val elapsed = step * fraction
            val reached = runner.copy(position = runner.position + (runnerEnd.position - runner.position) * fraction)
            player = reached
            recordProgress()
            updateDefenseStart(reached)
            defenders = if (fraction == 1f) after else before.mapIndexed { index, defender ->
                defender.copy(position = defender.position + (after[index].position - defender.position) * fraction)
            }
            if (defendersAreObstacles) {
                defenders.forEachIndexed { index, defender ->
                    if (defender.position.y >= reached.position.y) defenderRushes[index].hasPassedRunner = true
                }
            }
            knockbacks.advance(elapsed)
            remaining -= elapsed

            if (transferFirst) {
                knockbacks.transfer(transfer)
            } else if (contact != null && !tryPushContacts(strike, contact)) {
                status = RunStatus.Tackled
            }
        }
        checkForOutcome(strike)
    }

    private fun rushDownfield(defender: Player, rush: DefenderRush, runner: Player, speed: Float, seconds: Float): Player {
        val radius = defender.radiusIn(size)
        if (seconds <= 0f || defender.position.y + radius < camera.offsetY) return defender

        val distanceToRunner = runner.position.y - defender.position.y
        val cutDistance = 10f * radius
        val lateralSpeed = if (!rush.hasPassedRunner && distanceToRunner > 0f && distanceToRunner < cutDistance) {
            val laneDrift = minOf(5f * radius, size.width * 0.24f)
            val laneX = rush.laneX.coerceIn(radius, size.width - radius)
            val targetX = runner.position.x.coerceIn(laneX - laneDrift, laneX + laneDrift)
            // Ease into the cut so the defender's lane stays readable as it enters view.
            val approach = ((cutDistance - distanceToRunner) / (2f * radius)).coerceIn(0f, 1f)
            val lateralLimit = speed.coerceAtLeast(0f) * defenderCutSpeedRatio * approach
            ((targetX - defender.position.x) / seconds).coerceIn(-lateralLimit, lateralLimit)
        } else {
            0f
        }

        return defender.movedBy(FieldVector(lateralSpeed, speed), seconds, camera.fieldSize)
    }

    private class DefenderRush(val laneX: Float, var hasPassedRunner: Boolean = false)

    /** Bring in each wave once as the runner advances. */
    private fun addDefendersForProgress() {
        if (practice != null) return
        val runner = player ?: return
        val leadingEdge = runner.position.y - runner.radiusIn(size)
        val redZoneWaves = redZoneDifficulty?.redZoneWaves
        if (redZoneWaves != null) {
            addRedZoneWave(runner, leadingEdge, redZoneWaves)
            return
        }
        val milestones = (yardsBetweenWaves until 100 step yardsBetweenWaves).count { yardsGained ->
            leadingEdge <= camera.worldYAtYardsToGoal((100 - yardsGained).toFloat())
        }
        val wavesAlreadyHere = (defenders.size - startingDefenders) / defendersPerWave
        for (wave in wavesAlreadyHere until milestones) {
            val incoming = reinforcementWave(wave, runner)
            defenders = defenders + incoming
            if (defendersAreObstacles) defenderRushes.addAll(incoming.map { DefenderRush(it.position.x) })
        }
    }

    private fun addRedZoneWave(runner: Player, leadingEdge: Float, waveCount: Int) {
        if (nextRedZoneWave >= waveCount) return
        val waveFraction = nextRedZoneWave.toFloat() / (waveCount - 1)
        val releaseYards = DriveDifficulty.RED_ZONE_STARTING_YARDS -
            (DriveDifficulty.RED_ZONE_STARTING_YARDS - RED_ZONE_LAST_RELEASE_YARDS) * waveFraction
        if (leadingEdge > camera.worldYAtYardsToGoal(releaseYards)) return
        val previousWaveStart = defenderRushes.size - redZoneLanes[nextRedZoneWave - 1].size
        if ((previousWaveStart until defenderRushes.size).any { !defenderRushes[it].hasPassedRunner }) return

        val entryYards = RED_ZONE_FIRST_WAVE_YARDS - (RED_ZONE_FIRST_WAVE_YARDS - 1f) * waveFraction
        // A late wave still needs enough lead distance for the runner to react.
        val entryY = minOf(camera.worldYAtYardsToGoal(entryYards), leadingEdge - 5f * runner.radiusIn(size))
        val incoming = redZoneWave(nextRedZoneWave, entryY)
        defenders = defenders + incoming
        defenderRushes.addAll(incoming.map { DefenderRush(it.position.x) })
        nextRedZoneWave += 1
    }

    private fun redZoneWave(wave: Int, worldY: Float): List<Player> = redZoneLanes[wave].map { lane ->
        Player(FieldVector(size.width * lane, worldY), playerRadius).constrainedTo(camera.fieldSize)
    }

    private fun recordProgress() {
        fewestYardsRemaining = minOf(fewestYardsRemaining, yardsRemaining)
    }

    private fun reinforcementWave(wave: Int, runner: Player): List<Player> {
        val radius = runner.radiusIn(size)
        fun at(position: FieldVector) =
            Player(camera.screenToWorld(position), playerRadius).constrainedTo(camera.fieldSize)

        if (defendersAreObstacles) {
            val patterns = if (defendersPerWave == 2) pairedRushLanes else singleRushLanes
            val index = wave % patterns.size
            if (index == 0) {
                val next = patterns.shuffled(random)
                // Use each pattern once per cycle and avoid repeats across cycles.
                rushWaveOrder = if (next.first() == rushWaveOrder.lastOrNull()) {
                    next.drop(1) + listOf(next.first())
                } else next
            }
            val entryY = minOf(-radius, camera.worldToScreen(runner.position).y - 4f * radius)
            return rushWaveOrder[index].map { lane -> at(FieldVector(size.width * lane, entryY)) }
        }

        // The pursuit rules alternate sideline pairs with one upfield and one behind the runner.
        val pair = defendersPerWave == 2
        val alongSidelines = if (pair) wave % 2 == 0 else singleDefenderSidelines && wave % 2 == 1
        val lane = if (wave % 4 < 2) 0.28f else 0.72f
        val entries = when {
            alongSidelines && pair -> listOf(
                FieldVector(radius, size.height * lane),
                FieldVector(size.width - radius, size.height * (1f - lane)),
            )
            alongSidelines -> listOf(FieldVector(if (wave % 4 == 1) radius else size.width - radius, size.height * lane))
            pair -> listOf(
                FieldVector(size.width * lane, -2f * radius),
                FieldVector(size.width * (1f - lane), size.height + 2f * radius),
            )
            else -> {
                val lanes = listOf(0.2f, 0.8f, 0.4f, 0.6f)
                listOf(FieldVector(size.width * lanes[wave % lanes.size], -2f * radius))
            }
        }
        return entries.map { entry ->
            val defender = at(entry)
            // Move along the same edge if the runner is close to the planned entrance.
            if ((defender.position - runner.position).getDistance() >= 4f * radius) defender
            else at(
                if (alongSidelines) FieldVector(entry.x, size.height - entry.y)
                else FieldVector(size.width - entry.x, entry.y),
            )
        }
    }

    /**
     * Contact takes priority when a frame also reaches the goal line.
     * The runner's leading edge is center y minus radius because upfield is negative y.
     * The goal line must be visible before the runner can score.
     */
    private fun checkForOutcome(strike: RunnerMove? = null) {
        if (!isReady || status != RunStatus.Running) return
        val runner = player ?: return
        val swept = strike != null || knockbacks.hasPushes
        var contact = firstContact(runner, swept, strike)
        if (contact != null && tryPushContacts(strike, contact)) {
            contact = firstContact(runner, swept, strike)
        }

        if (contact != null) {
            if (swept) player = runner.copy(position = contact.runnerPosition).withinViewport()
            status = RunStatus.Tackled
        } else if (goalLineRevealed && runner.position.y - runner.radiusIn(size) <= camera.endZoneHeight) {
            status = RunStatus.Touchdown
        }
    }

    private val goalLineRevealed: Boolean
        get() = camera.offsetY <= if (followRunner) camera.endZoneHeight else 0f

    private fun tryPushContacts(strike: RunnerMove?, contact: Contact): Boolean {
        if (strike == null) return false
        val runner = player ?: return false
        val touching = defenders.indices.filter { index ->
            if (index in knockbacks) return@filter false
            val defender = defenders[index]
            // Swept positions can round to just outside contact at the same impact.
            val radius = runner.radiusIn(size) + defender.radiusIn(size) + strikeReach + contactTolerance
            index == contact.index || (defender.position - runner.position).getDistanceSquared() <= radius * radius
        }
        val firstDirection = strike.pushDirection(contact.defenderPosition - contact.runnerPosition)
        if (touching.size == 1 && firstDirection == null) return false

        // Keep the move's physical reach when the marked yards get longer.
        val knockbackPlayingHeight = camera.playingHeightFor(knockbackFieldScreens)
        val distance = strike.pushYards * knockbackPlayingHeight / 100f
        // The impact adds 80 dp over the 320 ms glide before any wall clamp.
        val extraInitialSpeed = 500f * playerRadius / 18f
        for (index in touching) {
            val offset = defenders[index].position - runner.position
            val direction = if (touching.size > 1) offset.unitDirectionOrNull() ?: runnerFacing
                else firstDirection ?: runnerFacing
            val spinDirection = when {
                strike != RunnerMove.Spin -> 0f
                direction.x < 0f -> -1f
                else -> 1f
            }
            knockbacks.start(index, direction, distance, strike.chainLimit, extraInitialSpeed, spinDirection)
            if (practice == PracticeLesson.Spin && strike == RunnerMove.Spin) practicedSpinContact = true
        }
        return true
    }

    /** Choose the earliest crossing. Spawn order breaks a tie between defenders. */
    private fun firstContact(
        runner: Player,
        swept: Boolean,
        strike: RunnerMove? = null,
        previousRunner: Player? = null,
        previousDefenders: List<Player>? = null,
        currentDefenders: List<Player> = defenders,
    ): Contact? {
        var earliest: Contact? = null
        val runnerStart = previousRunner?.position ?: runner.position
        for ((index, defender) in currentDefenders.withIndex()) {
            if (index in knockbacks) continue
            if (!swept) {
                if (runner.touches(defender, size)) return Contact(index, 1f, runner.position, defender.position)
                continue
            }

            val defenderStart = previousDefenders?.get(index)?.position ?: defender.position
            val radius = runner.radiusIn(size) + defender.radiusIn(size)
            val relativeStart = defenderStart - runnerStart
            val relativeEnd = defender.position - runner.position
            val strikeFraction = strike?.let { move ->
                firstContactFraction(relativeStart, relativeEnd, radius + strikeReach)?.takeIf { fraction ->
                    val contact = relativeStart + (relativeEnd - relativeStart) * fraction
                    // Only a shove gets extra reach. A tackle still needs physical contact.
                    move.pushDirection(contact) != null
                }
            }
            val fraction = strikeFraction ?: firstContactFraction(relativeStart, relativeEnd, radius) ?: continue
            if (earliest == null || fraction < earliest.fraction) {
                earliest = Contact(
                    index, fraction,
                    runnerStart + (runner.position - runnerStart) * fraction,
                    defenderStart + (defender.position - defenderStart) * fraction,
                )
            }
        }
        return earliest
    }

    private data class Contact(
        val index: Int,
        val fraction: Float,
        val runnerPosition: FieldVector,
        val defenderPosition: FieldVector,
    )


    private val strikeReach: Float get() = strikeReachDp * playerRadius / 18f

    companion object {
        fun redZone(playerRadius: Float, difficulty: DriveDifficulty = DriveDifficulty.Easy): ArenaState = ArenaState(
            playerRadius,
            fieldScreens = 5f,
            followRunner = true,
            knockbackFieldScreens = 2.5f,
            extraEndZoneYards = 5f,
            defenderStartYards = 100f - DriveDifficulty.RED_ZONE_STARTING_YARDS,
            redZoneDifficulty = difficulty,
            defendersAreObstacles = true,
            defenderCutSpeedRatio = difficulty.defenderCutSpeedRatio,
        )

        private const val RED_ZONE_FIRST_WAVE_YARDS = 20f
        private const val RED_ZONE_LAST_RELEASE_YARDS = 9f
        private const val RED_ZONE_SNAP_DELAY_SECONDS = 2.0
        private val redZoneLanes = listOf(
            listOf(0.24f, 0.58f),
            listOf(0.42f, 0.76f),
            listOf(0.20f, 0.80f),
            listOf(0.25f, 0.56f),
            listOf(0.44f, 0.75f),
            listOf(0.22f, 0.78f),
        )
        private const val strikeReachDp = 4f
        private const val contactTolerance = 0.002f
        private val upfield = FieldVector(0f, -1f)
        private val openingSideLanes = listOf(0.17f, 0.34f, 0.66f, 0.83f)
        private val singleRushLanes = listOf(listOf(0.5f), listOf(0.13f), listOf(0.87f))
        private val pairedRushLanes = listOf(listOf(0.13f, 0.5f), listOf(0.5f, 0.87f), listOf(0.13f, 0.87f))
    }
}
