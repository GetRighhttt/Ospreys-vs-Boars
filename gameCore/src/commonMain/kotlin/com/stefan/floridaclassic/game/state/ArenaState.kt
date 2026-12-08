package com.stefan.floridaclassic.game.state

import com.stefan.floridaclassic.game.model.ActiveRunnerMove
import com.stefan.floridaclassic.game.model.DriveDifficulty
import com.stefan.floridaclassic.game.model.FieldVector
import com.stefan.floridaclassic.game.model.FieldSize
import com.stefan.floridaclassic.game.model.RunStatus
import com.stefan.floridaclassic.game.model.Player
import com.stefan.floridaclassic.game.model.RunnerMove
import com.stefan.floridaclassic.game.physics.chasing
import com.stefan.floridaclassic.game.physics.firstContactFraction
import com.stefan.floridaclassic.game.physics.touches
import kotlin.math.ceil

/**
 * Owns the runner, defenders, and measured field bounds for one arena composition.
 *
 * Resize creates the initial players or constrains existing positions. A frame
 * moves the runner first, then directs every defender toward its updated position.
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
    private val redZoneChallenge: Boolean = false,
) {
    init {
        require(defendersPerWave in 1..2)
        val defenderCounts = if (redZoneChallenge) 3..5 else 1..4
        require(startingDefenders in defenderCounts)
        require(yardsBetweenWaves in 1..100)
    }

    private var defenseHasStarted = !redZoneChallenge && defenderStartYards == 0f
    private val moves = RunnerMoves()
    private val knockbacks = DefenderKnockbacks()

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

    private fun FieldVector.unitDirectionOrNull(): FieldVector? {
        val length = getDistance()
        return if (length > 0f && length.isFinite()) this / length else null
    }

    val camera = FieldCamera(fieldScreens, extraEndZoneYards, startAtFarEnd = redZoneChallenge)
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

    val yardsRemaining: Float
        get() = if (redZoneReady) redZoneStartingYards
        else player?.let { camera.yardsToGoal(it.position.y - it.radiusIn(size)) } ?: 100f

    private var fewestYardsRemaining = 100f
    val farthestYardsGained: Int
        get() = 100 - ceil(fewestYardsRemaining).toInt()

    val isRunning: Boolean
        get() = isReady && status == RunStatus.Running

    val isReady: Boolean
        get() = player != null && defenders.isNotEmpty() && size.width > 0f && size.height > 0f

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
        camera.resize(bounds)
        size = bounds
        val offsetChange = FieldVector(0f, camera.offsetY - oldOffset)
        val placeFormation = player == null || redZoneReady
        player = if (placeFormation) startingRunner().withinViewport()
        else player?.let { it.copy(position = it.position + offsetChange).withinViewport() }
        defenders = if (placeFormation) {
            startingDefense()
        } else {
            defenders.map { it.copy(position = it.position + offsetChange).constrainedTo(camera.fieldSize) }
        }
        checkForOutcome()
    }

    private fun startingRunner(): Player {
        val centerY = if (redZoneChallenge) {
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

        return if (redZoneChallenge) {
            val front = camera.worldYAtYardsToGoal(12f)
            val safety = camera.worldYAtYardsToGoal(4f)
            buildList {
                add(defender(0.23f, front))
                add(defender(0.77f, front))
                if (startingDefenders == 3) {
                    add(defender(0.5f, safety))
                } else {
                    add(defender(0.34f, safety))
                    add(defender(0.66f, safety))
                    if (startingDefenders == 5) {
                        add(defender(0.5f, camera.worldYAtYardsToGoal(8f)))
                    }
                }
            }
        } else {
            // The first two defenders show in front of help coming from farther upfield.
            val front = camera.offsetY + size.height * 0.15f
            val deep = camera.offsetY + size.height * 0.06f
            when (startingDefenders) {
                1 -> listOf(defender(0.5f, front))
                2 -> listOf(defender(0.22f, front), defender(0.78f, front))
                3 -> listOf(defender(0.22f, front), defender(0.78f, front), defender(0.5f, deep))
                else -> listOf(
                    defender(0.22f, front), defender(0.78f, front),
                    defender(0.35f, deep), defender(0.65f, deep),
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
        runnerFacing = upfield
        moves.reset()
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
     * Each defender then chases the runner's new position.
     *
     * Check contact between movement steps so either player's move can end the run.
     */
    fun update(direction: FieldVector, runnerSpeed: Float, defenderSpeed: Float, elapsedSeconds: Float, scrollSpeed: Float = 0f) {
        if (!isRunning || !elapsedSeconds.isFinite()) return
        val steering = if (moves.isActive) null else direction.unitDirectionOrNull()
        if (redZoneReady) {
            if (steering == null) return
            defenseHasStarted = true
        }
        // Treat steering as intent so standing still or scrolling never turns the runner.
        steering?.let { runnerFacing = it }
        var remaining = elapsedSeconds.coerceAtLeast(0f).toDouble()
        do {
            val strike = moves.strike
            val contactStep = if (strike != null || knockbacks.hasPushes) 1.0 / 120.0 else Double.POSITIVE_INFINITY
            val step = minOf(remaining, moves.untilBoundary(), contactStep)
            advanceFrame(direction, runnerSpeed, defenderSpeed, step, scrollSpeed, strike)
            moves.advance(step)
            remaining -= step
        } while (remaining > 0.0 && isRunning)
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
        val destination = carriedRunner.copy(position = carriedRunner.position + displacement)
            .constrainedTo(camera.fieldSize).withinViewport()

        if (specialContact) {
            advanceSpecialContacts(destination, defenderSpeed, seconds, strike)
            if (isRunning) addDefendersForProgress()
        } else {
            player = destination
            recordProgress()
            // Ordinary steering keeps the runner-first contact rule.
            checkForOutcome()
            if (!isRunning) return
            addDefendersForProgress()
            val pursuitTime = chaseSeconds(runner, destination, seconds)
            updateDefenseStart(destination)
            defenders = defenders.map { it.chasing(destination.position, defenderSpeed, pursuitTime, camera.fieldSize) }
            checkForOutcome()
        }
    }

    /** Give defenders only the part of the frame after the runner crosses the line. */
    private fun chaseSeconds(start: Player, end: Player, seconds: Float): Float {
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
    private fun advanceSpecialContacts(destination: Player, speed: Float, seconds: Float, strike: RunnerMove?) {
        var remaining = seconds
        while (remaining > 0f && isRunning) {
            val runner = player ?: return
            val step = minOf(remaining, knockbacks.untilBoundary())
            val runnerMovement = destination.position - runner.position
            val runnerEnd = runner.copy(position = runner.position + runnerMovement * (step / remaining))
            val before = defenders
            val field = camera.fieldSize
            val pursuitTime = chaseSeconds(runner, runnerEnd, step)
            val after = before.mapIndexed { index, defender ->
                knockbacks.move(index, defender, step, field)
                    ?: defender.chasing(runnerEnd.position, speed, pursuitTime, field)
            }
            val transfer = knockbacks.firstTransfer(before, after, size)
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

    /**
     * The difficulty sets how many yards separate waves. The defender count
     * records which waves arrived, so crossing the same line twice adds none.
     */
    private fun addDefendersForProgress() {
        if (redZoneChallenge) return
        val runner = player ?: return
        val leadingEdge = runner.position.y - runner.radiusIn(size)
        val milestones = (yardsBetweenWaves until 100 step yardsBetweenWaves).count { yardsGained ->
            leadingEdge <= camera.worldYAtYardsToGoal((100 - yardsGained).toFloat())
        }
        val wavesAlreadyHere = (defenders.size - startingDefenders) / defendersPerWave
        for (wave in wavesAlreadyHere until milestones) {
            defenders = defenders + reinforcementWave(wave, runner)
        }
    }

    private fun recordProgress() {
        fewestYardsRemaining = minOf(fewestYardsRemaining, yardsRemaining)
    }

    /** Alternate sideline pairs with one upfield and one behind the runner. */
    private fun reinforcementWave(wave: Int, runner: Player): List<Player> {
        val radius = runner.radiusIn(size)
        fun at(position: FieldVector) =
            Player(camera.screenToWorld(position), playerRadius).constrainedTo(camera.fieldSize)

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
     * A touchdown requires the camera to finish its travel, which keeps the runner
     * on the visible field until the far end zone is fully revealed.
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
        } else if (camera.offsetY == 0f && runner.position.y - runner.radiusIn(size) <= camera.endZoneHeight) {
            status = RunStatus.Touchdown
        }
    }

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

        val distance = strike.pushYards * camera.playingHeight / 100f
        // 600 dp/s starts close to 10 dp per frame at 60 Hz. The glide eases from there.
        val extraInitialSpeed = 600f * playerRadius / 18f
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
            fieldScreens = 2.5f,
            extraEndZoneYards = 5f,
            defenderStartYards = 100f - redZoneStartingYards,
            startingDefenders = difficulty.redZoneDefenders,
            redZoneChallenge = true,
        )

        private const val redZoneStartingYards = 20f
        private const val strikeReachDp = 4f
        private const val contactTolerance = 0.002f
        private val upfield = FieldVector(0f, -1f)
    }
}
