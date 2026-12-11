package com.example

import com.example.game.CarPhysicsEngine
import com.example.game.TrackSpline
import com.example.model.CarPaint
import com.example.model.CarSpec
import com.example.model.ControlInputs
import com.example.model.RaceMode
import com.example.model.TrafficVehicleType
import com.example.model.WorldZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class CarPhysicsTest {
    @Test
    fun trackSpline_isClosedAndHasValidLength() {
        val track = TrackSpline()
        assertTrue(track.totalLength > 800f)
        assertTrue(track.miniMapPoints.size > 20)
        val start = track.samples.first()
        val end = track.samples.last()
        val gap = (start.position - end.position).length()
        assertTrue("Track closing gap should be small, was $gap", gap < 15f)
    }

    @Test
    fun carAcceleratesAndSteersSmoothly() {
        val track = TrackSpline()
        val physics = CarPhysicsEngine(track)
        physics.resetSession(
            spec = CarSpec.ALL.first(),
            paint = CarPaint.CRIMSON,
            mode = RaceMode.FREE_DRIVE,
            savedBestLapMs = null,
        )

        val initialHeading = physics.headingRad
        var latest = physics.update(0.016f, ControlInputs(throttle = 1f))
        repeat(60) {
            latest = physics.update(0.016f, ControlInputs(throttle = 1f))
        }
        assertTrue("Car should accelerate above 60 km/h, was ${latest.speedKmh}", latest.speedKmh > 60)

        // Steer right (positive steer -> heading decreases)
        repeat(30) {
            latest = physics.update(0.016f, ControlInputs(throttle = 1f, steer = 1f))
        }
        assertTrue("Steer right should turn heading clockwise", physics.headingRad < initialHeading - 0.1f)
    }

    @Test
    fun barrierClamping_keepsCarInsideTrackCorridor() {
        val track = TrackSpline()
        val physics = CarPhysicsEngine(track)
        physics.resetSession(
            spec = CarSpec.ALL.first(),
            paint = CarPaint.SAPPHIRE,
            mode = RaceMode.FREE_DRIVE,
            savedBestLapMs = null,
        )

        // Drive hard right into barrier
        repeat(150) {
            physics.update(0.016f, ControlInputs(throttle = 1f, steer = 0.65f))
        }
        val proj = track.projectPoint(physics.posX, physics.posZ)
        assertTrue(
            "Car lateral offset ${proj.lateralOffset} must stay inside barrier ${track.barrierOffset}",
            abs(proj.lateralOffset) <= track.barrierOffset,
        )
    }

    @Test
    fun raceMode_spawnsThreeAiRacers() {
        val track = TrackSpline()
        val physics = CarPhysicsEngine(track)
        physics.resetSession(
            spec = CarSpec.ALL.first(),
            paint = CarPaint.CRIMSON,
            mode = RaceMode.RACE_3_LAPS,
            savedBestLapMs = null,
        )
        assertEquals(3, physics.aiRacers.size)
    }

    @Test
    fun trackIncludesShortcutExpresswayRampsAndNoBombs() {
        val track = TrackSpline()
        assertTrue("Shortcut should have valid samples", track.shortcutSamples.size > 20)
        assertTrue("Shortcut mini-map points should be populated", track.shortcutMiniMapPoints.size > 5)
        assertTrue("Northern Expressway should have valid samples", track.expresswaySamples.size > 20)
        assertTrue("Northern Expressway mini-map points should be populated", track.expresswayMiniMapPoints.size > 5)
        assertTrue("Track should have jump ramps", track.jumpRamps.size >= 4)
        assertTrue("All hazard bombs must be removed", track.bombSpawns.isEmpty())
        assertTrue("Main barrier should open at shortcut entry", track.isMainBarrierOpenAt(track.shortcutEntryMainIdx, 1f))
        assertTrue("Main barrier should open at shortcut exit", track.isMainBarrierOpenAt(track.shortcutExitMainIdx, -1f))
        assertTrue("Main barrier should open at expressway entry", track.isMainBarrierOpenAt(track.expresswayEntryMainIdx, 1f))
        assertTrue("Main barrier should open at expressway exit", track.isMainBarrierOpenAt(track.expresswayExitMainIdx, 1f))
    }

    @Test
    fun noBombsSpawnAndExpresswayIsDrivable() {
        val track = TrackSpline()
        val physics = CarPhysicsEngine(track)
        physics.resetSession(
            spec = CarSpec.ALL.first(),
            paint = CarPaint.CRIMSON,
            mode = RaceMode.FREE_DRIVE,
            savedBestLapMs = null,
        )
        assertTrue("Physics engine should have zero bombs", physics.bombs.isEmpty())

        // Drive straight down the main avenue straightaway (~1.9s) with zero bomb damage
        var latest = physics.update(0.016f, ControlInputs(throttle = 1f))
        repeat(120) {
            latest = physics.update(0.016f, ControlInputs(throttle = 1f))
        }
        assertEquals("Driving down main avenue must keep 100% health with bombs removed (alert=${latest.recentAlert})", 100, latest.carHealth)

        // Teleport near Northern Expressway entry and steer onto it
        physics.teleportToSample(track.expresswayEntryMainIdx, laneOffset = 4.0f)
        var enteredExpressway = false
        for (i in 0 until 180) {
            val expProj = track.projectExpressway(physics.posX, physics.posZ)
            val targetIdx = (expProj.sample.index + 6).coerceAtMost(track.expresswaySamples.lastIndex)
            val targetPos = track.expresswaySamples[targetIdx].position
            val dx = targetPos.x - physics.posX
            val dz = targetPos.z - physics.posZ
            val len = kotlin.math.hypot(dx, dz).coerceAtLeast(0.01f)
            val fwdX = kotlin.math.sin(physics.headingRad)
            val fwdZ = kotlin.math.cos(physics.headingRad)
            val cross = fwdX * (dz / len) - fwdZ * (dx / len)
            val steerCmd = (cross * 2.8f).coerceIn(-1f, 1f)
            latest = physics.update(0.016f, ControlInputs(throttle = 1f, steer = steerCmd))
            if (latest.isOnShortcut) {
                enteredExpressway = true
                break
            }
        }
        assertTrue("Car should smoothly drive onto the Northern Expressway", enteredExpressway)
    }

    @Test
    fun wallCollision_damagesAndCanIgniteAndExplodeWithRepair() {
        val track = TrackSpline()
        val physics = CarPhysicsEngine(track)
        physics.resetSession(
            spec = CarSpec.ALL.first(),
            paint = CarPaint.CRIMSON,
            mode = RaceMode.FREE_DRIVE,
            savedBestLapMs = null,
        )

        // Ping-pong at high speed between left and right barriers until health drops <= 40% (fire) and 0% (explosion)
        var latest = physics.update(0.016f, ControlInputs(throttle = 1f))
        var sawFireBeforeExplosion = false
        var targetRightDot = 0.55f
        for (i in 0 until 2000) {
            val proj = track.projectPoint(physics.posX, physics.posZ)
            if (proj.lateralOffset > 7.2f) targetRightDot = -0.55f
            if (proj.lateralOffset < -7.2f) targetRightDot = 0.55f
            val fwdX = kotlin.math.sin(physics.headingRad)
            val fwdZ = kotlin.math.cos(physics.headingRad)
            val rightDot = fwdX * proj.sample.right.x + fwdZ * proj.sample.right.z
            val steerCmd = ((targetRightDot - rightDot) * 2.5f).coerceIn(-1f, 1f)
            latest = physics.update(0.016f, ControlInputs(throttle = 1f, nitro = true, steer = steerCmd))
            if (latest.isOnFire && !latest.isExploded) {
                sawFireBeforeExplosion = true
            }
            if (latest.isExploded) break
        }
        assertTrue("Car should catch fire at low health before exploding (hp=${latest.carHealth})", sawFireBeforeExplosion)
        assertTrue("Car should explode when health reaches 0%", latest.isExploded)
        assertEquals(0, latest.carHealth)

        physics.repairAndRespawn()
        val afterRepair = physics.update(0.016f, ControlInputs())
        assertEquals(100, afterRepair.carHealth)
        assertTrue(!afterRepair.isExploded)
        assertTrue(!afterRepair.isOnFire)
    }

    @Test
    fun aiCarCollision_causesMildDamageOnly() {
        val track = TrackSpline()
        val physics = CarPhysicsEngine(track)
        physics.resetSession(
            spec = CarSpec.ALL.first(),
            paint = CarPaint.CRIMSON,
            mode = RaceMode.RACE_3_LAPS,
            savedBestLapMs = null,
        )

        // Wait out 3.4s countdown, then boost straight ahead into Titan V8 starting in the same -2.4m lane
        var latest = physics.update(0.016f, ControlInputs())
        var bumpedCar = false
        for (i in 0 until 450) {
            val inputs = if (i < 215) {
                ControlInputs()
            } else {
                ControlInputs(throttle = 1f, nitro = true, steer = 0f)
            }
            latest = physics.update(0.016f, inputs)
            if (latest.recentAlert?.startsWith("CAR BUMP") == true) {
                bumpedCar = true
                break
            }
        }
        assertTrue("Player should be able to bump into the AI rival car ahead", bumpedCar)
        assertTrue(
            "Car-to-car bump should deal mild damage (2%-6%), leaving health in 94..98%, was ${latest.carHealth}",
            latest.carHealth in 94..98,
        )
    }

    @Test
    fun jumpRamp_launchesCarAirborne() {
        val track = TrackSpline()
        val physics = CarPhysicsEngine(track)
        physics.resetSession(
            spec = CarSpec.ALL.first(),
            paint = CarPaint.SAPPHIRE,
            mode = RaceMode.FREE_DRIVE,
            savedBestLapMs = null,
        )

        var sawAirborne = false
        for (i in 0 until 220) {
            // Drift slightly left on the straight to line up with the main straight jump ramp (at -3.0m)
            val steer = when {
                i in 10..24 -> -0.35f
                i in 25..39 -> 0.35f
                else -> 0f
            }
            val latest = physics.update(0.016f, ControlInputs(throttle = 1f, nitro = true, steer = steer))
            if (latest.isAirborne || physics.velY > 3.5f) {
                sawAirborne = true
                break
            }
        }
        assertTrue("Driving onto the 3D jump ramp at speed should launch the car high", sawAirborne)
    }

    @Test
    fun openWorldNetwork_containsAllZonesConnectorsAndWaterfalls() {
        val track = TrackSpline()
        val zones = track.samples.map { it.zone }.toSet()
        assertEquals(WorldZone.entries.toSet(), zones)
        assertTrue("Cross-highway connector road must be generated", track.connectorSamples.size > 20)
        assertTrue("Connector mini-map points must be populated", track.connectorMiniMapPoints.size > 5)
        assertTrue("Open world should include cascading waterfalls", track.waterfalls.size >= 2)
    }

    @Test
    fun trafficAndSectorMissions_spawnAndInitializeCheckpoints() {
        val track = TrackSpline()
        val physics = CarPhysicsEngine(track)
        physics.resetSession(
            spec = CarSpec.ALL.first(),
            paint = CarPaint.CRIMSON,
            mode = RaceMode.BRIDGE_RACE,
            savedBestLapMs = null,
        )

        assertTrue("Traffic should spawn cars, buses, and trucks", physics.trafficVehicles.size >= 10)
        val types = physics.trafficVehicles.map { it.type }.toSet()
        assertTrue(types.contains(TrafficVehicleType.SEDAN))
        assertTrue(types.contains(TrafficVehicleType.BUS))
        assertTrue(types.contains(TrafficVehicleType.TRUCK))

        val initial = physics.update(0.016f, ControlInputs())
        assertTrue("Bridge race should publish multiple checkpoints", initial.totalCheckpoints >= 4)
        assertEquals(0, initial.checkpointIndex)
        assertTrue(initial.nextCheckpointMapDot != null)
        assertTrue(initial.trafficMapDots.isNotEmpty())
    }

    @Test
    fun grandIslandMap_allRegionsAndTeleportationWorkSmoothly() {
        val track = TrackSpline()
        assertEquals(WorldZone.entries.toSet(), track.regionAnchors.map { it.zone }.toSet())
        assertTrue("Map must expose POIs for legends", track.worldPois.size >= 15)
        assertTrue("Mini-map segments should cover every road section", track.miniMapSegments.size >= 15)

        val physics = CarPhysicsEngine(track)
        physics.resetSession(
            spec = CarSpec.ALL.first(),
            paint = CarPaint.CRIMSON,
            mode = RaceMode.FREE_DRIVE,
            savedBestLapMs = null,
        )

        val targetZones = listOf(
            WorldZone.AIRPORT,
            WorldZone.LIGHTHOUSE_POINT,
            WorldZone.DESERT_AREA,
            WorldZone.MILITARY_BASE,
            WorldZone.MOUNTAIN,
            WorldZone.VALLEY_BRIDGE,
        )
        for (zone in targetZones) {
            val idx = track.sampleIndexForZone(zone)
            physics.teleportToSample(idx)
            var telemetry = physics.update(0.016f, ControlInputs(throttle = 1f))
            assertEquals("Teleported car must be inside $zone", zone, telemetry.currentZone)
            repeat(45) {
                telemetry = physics.update(0.016f, ControlInputs(throttle = 1f))
            }
            assertTrue("Car must accelerate smoothly after teleporting to $zone", telemetry.speedKmh > 40)
            assertTrue("Free Roam must never show Wrong Way", !telemetry.isWrongWay)
        }
    }
}
