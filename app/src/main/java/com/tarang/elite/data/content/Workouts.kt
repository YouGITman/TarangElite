package com.tarang.elite.data.content

import com.tarang.elite.data.db.ExerciseEntity
import com.tarang.elite.data.db.ScheduleDayEntity
import com.tarang.elite.data.db.WorkoutEntity

enum class DayKind(val label: String) {
    WORKOUT("Workout"), CLASS("Class"), REST("Rest");

    companion object {
        fun of(raw: String): DayKind = entries.firstOrNull { it.name == raw } ?: REST
    }
}

enum class Place(val label: String) {
    HOME("Home"), GYM("Gym");

    companion object {
        fun of(raw: String): Place = entries.firstOrNull { it.name == raw } ?: HOME
    }
}

val ScheduleDayEntity.dayKind: DayKind get() = DayKind.of(kind)
val ScheduleDayEntity.place: Place get() = Place.of(preferredPlace)
val WorkoutEntity.placeEnum: Place get() = Place.of(place)

/** Full weekday name for 1 = Monday … 7 = Sunday. */
fun dayName(dayOfWeek: Int): String = java.time.DayOfWeek.of(dayOfWeek)
    .getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.UK)

fun dayShort(dayOfWeek: Int): String = java.time.DayOfWeek.of(dayOfWeek)
    .getDisplayName(java.time.format.TextStyle.SHORT, java.util.Locale.UK)

/**
 * The starting programme, written into the database on first launch of v4.
 * Everything here is editable in the app afterwards (Train tab).
 */
object ProgrammeSeed {

    private class Ex(
        val id: String, val name: String, val sets: Int, val reps: String, val equipment: String,
        val notes: String, val altName: String, val altReps: String, val altNotes: String, val howTo: String,
    )

    private class W(
        val id: String, val name: String, val place: Place, val duration: String,
        val intensity: String, val goal: String, val exercises: List<Ex>,
    )

    private val workouts = listOf(
        W(
            "tuesday", "Home Lower Body", Place.HOME, "15–20 mins", "Moderate",
            "Lower body maintenance without disrupting sleep",
            listOf(
                Ex("goblet-squat", "Goblet Squats", 3, "15", "8 kg kettlebell",
                    "Keep chest up, squat to depth", "Bodyweight Squats", "20", "Slow and controlled",
                    "Hold kettlebell at chest, feet shoulder-width, push knees out"),
                Ex("band-glute-bridge", "Banded Glute Bridges", 3, "15", "Green fabric band",
                    "Squeeze glutes at top, hold 2 seconds", "Double-Leg Glute Bridges", "20", "No band needed",
                    "Band above knees, drive through heels, squeeze at top"),
                Ex("sl-rdl", "Single-Leg Romanian Deadlifts", 3, "10 each leg", "5 kg kettlebell",
                    "Feel the hamstring stretch, keep back flat", "Good Mornings", "15", "Both feet planted",
                    "Hinge at hip, reach the bell towards the floor, slight knee bend"),
                Ex("wall-sit", "Wall Sit", 3, "45 seconds", "Wall",
                    "Thighs parallel to floor, back flat against wall", "Wall Sit (higher)", "30 seconds", "Higher position",
                    "Back against wall, slide down to 90°, hold position"),
                Ex("dead-bugs", "Dead Bugs", 3, "10 each side", "None",
                    "Keep lower back pressed to floor", "Bird Dogs", "8 each side", "On hands and knees",
                    "Arms up, extend opposite arm and leg, return slowly"),
            ),
        ),
        W(
            "thursday", "Gym Leg Day", Place.GYM, "45–55 mins", "High",
            "Build the legs — your priority session",
            listOf(
                Ex("barbell-box-squat", "Barbell Box Squat", 4, "6–8", "Barbell + box",
                    "Progress from 40 kg — add 2.5 kg when you hit 8 reps", "Goblet Box Squat", "10–12", "Use a heavy dumbbell",
                    "Bar on upper back, sit back to box, pause, drive up explosively"),
                Ex("leg-press", "Leg Press", 3, "10–12", "Leg press machine",
                    "Go heavy, full depth, don't lock knees at the top", "Bulgarian Split Squat", "10 each leg", "Rear foot elevated",
                    "Feet shoulder-width on platform, lower until 90°, press through heels"),
                Ex("romanian-deadlift", "Romanian Deadlift", 3, "8–10", "Barbell or dumbbells",
                    "Feel the hamstring stretch, keep the bar close", "Kettlebell RDL", "12", "Single or double kettlebell",
                    "Hinge at hips, push hips back, slight knee bend"),
                Ex("walking-lunges", "Walking Lunges", 3, "12 each leg", "Bodyweight or dumbbells",
                    "Big steps, knee tracks over toe", "Reverse Lunges", "10 each leg", "Stationary, step back",
                    "Step forward, lower back knee towards floor, push through front heel"),
                Ex("leg-curl", "Leg Curl Machine", 3, "12–15", "Leg curl machine",
                    "Squeeze at the top, slow negative", "Nordic Curl Negatives", "5–6", "Lower slowly, push back up",
                    "Curl heels towards glutes, squeeze, 3-second negative"),
                Ex("calf-raises", "Standing Calf Raises", 3, "15–20", "Calf machine or step",
                    "Full stretch at bottom, pause at top", "Single-Leg Calf Raises", "12 each", "Bodyweight on step",
                    "Rise onto toes, squeeze at top, lower below platform level"),
            ),
        ),
        W(
            "homeLegs", "Home Leg Day", Place.HOME, "35–40 mins", "High",
            "Leg day when you can't get to the gym — kettlebells, step and bands",
            listOf(
                Ex("hl-goblet-step", "Goblet Squat to Step", 4, "12–15", "8 kg kettlebell + step (low)",
                    "Tap the step, don't sit; 3-second lowering", "Bodyweight Box Squat", "20", "Slow tempo",
                    "Bell at chest, sit hips back to touch the step, drive up through heels"),
                Ex("hl-bulgarian", "Bulgarian Split Squat", 3, "10 each leg", "Step (mid) + 5 kg kettlebell",
                    "Rear foot on the step, front shin near vertical", "Split Squat", "10 each leg", "Both feet on floor",
                    "Lower straight down until the back knee nearly touches, push through front heel"),
                Ex("hl-band-rdl", "Banded Romanian Deadlift", 3, "12", "Centr bar + heavy & X-heavy tube bands",
                    "Stand on the bands, clip both to the bar; slow hinge", "Kettlebell RDL", "12", "8 kg bell",
                    "Push hips back with soft knees, bar slides down thighs, squeeze glutes to stand"),
                Ex("hl-step-ups", "Step-Ups", 3, "10 each leg", "Step (top) + 5 kg kettlebell",
                    "Drive through the top foot, no push-off from the floor", "Step-Ups (lower step)", "12 each leg", "Bodyweight",
                    "Whole foot on the step, stand tall, control the way down"),
                Ex("hl-lateral-walk", "Lateral Band Walks", 3, "12 each way", "Black fabric band",
                    "Band above knees, stay low, toes forward", "Lateral Band Walks", "12 each way", "Green band",
                    "Quarter squat, step sideways keeping tension on the band"),
                Ex("hl-calf", "Single-Leg Calf Raises", 3, "15 each", "Step",
                    "Full stretch at the bottom, 1-second pause at top", "Double-Leg Calf Raises", "20", "Both feet",
                    "Ball of foot on the step edge, rise high, lower heel below the step"),
            ),
        ),
        W(
            "homeUpper", "Home Upper & Core", Place.HOME, "30 mins", "Moderate",
            "Upper body on the Centr kit — door anchor, bar and tube bands",
            listOf(
                Ex("hu-chest-press", "Banded Chest Press", 3, "12–15", "Door anchor (chest height) + D-handles",
                    "Step forward until there's tension at the start", "Incline Press-Ups", "15", "Hands on the step",
                    "Face away from the door, press handles forward and together, slow return"),
                Ex("hu-row", "Banded Seated Row", 3, "15", "Door anchor (low) + Centr bar",
                    "Pull to lower ribs, pause, squeeze shoulder blades", "One-Arm Kettlebell Row", "12 each", "8 kg bell",
                    "Sit tall facing the door, pull the bar to your ribs, control the return"),
                Ex("hu-ohp", "Banded Overhead Press", 3, "12", "Centr bar + tube bands under feet",
                    "Ribs down, no leaning back", "Kettlebell Press", "10 each arm", "5 kg bell",
                    "Stand on bands, press the bar overhead, lower to shoulders"),
                Ex("hu-pulldown", "Kneeling Banded Pulldown", 3, "15", "Door anchor (high) + D-handles",
                    "Elbows down to your sides, chest proud", "Straight-Arm Pulldown", "15", "Lighter band",
                    "Kneel facing the door, pull handles down to shoulders"),
                Ex("hu-curl", "Banded Bicep Curls", 2, "15", "Centr bar + medium tube band",
                    "Elbows pinned, slow lowering", "Kettlebell Curls", "12", "5 kg bell",
                    "Stand on the band, curl the bar to shoulders, 3-second lowering"),
                Ex("hu-tricep", "Overhead Band Tricep Extension", 2, "15", "Light tube band",
                    "Elbows point forward, full stretch", "Diamond Press-Ups", "10", "Knees down if needed",
                    "Band under back foot, extend arms overhead, lower behind the head"),
                Ex("hu-deadbug", "Weighted Dead Bugs", 3, "10 each side", "1.14 kg hand weights",
                    "Lower back glued to the floor", "Dead Bugs", "10 each side", "No weights",
                    "Weights above chest, extend opposite arm and leg slowly"),
            ),
        ),
        W(
            "weekendHome", "Home Full-Body Circuit", Place.HOME, "20–25 mins", "Moderate",
            "Keep momentum on kids' weekends",
            listOf(
                Ex("kb-swings", "Kettlebell Swings", 3, "20", "8 kg kettlebell",
                    "Hip hinge, snap hips forward, arms just guide", "Bodyweight Hip Thrusts", "25", "Fast and explosive",
                    "Hike the bell back, snap hips, let it float to chest height"),
                Ex("press-ups", "Press-Ups", 3, "15 (or max)", "None",
                    "Full range, chest to floor, elbows at 45°", "Incline Press-Ups", "20", "Hands on the step",
                    "Hands outside shoulders, lower chest to floor, push back up"),
                Ex("reverse-lunges-home", "Reverse Lunges", 3, "12 each leg", "5 kg kettlebell",
                    "Step back, lower knee towards floor", "Bodyweight Squats", "20", "Slow tempo",
                    "Step back into a lunge, push through front heel to return"),
                Ex("band-rows", "Banded Rows", 3, "15", "Door anchor + tube band + D-handles",
                    "Squeeze shoulder blades, pause at contraction", "Doorframe Rows", "12", "Lean back, pull chest to door",
                    "Anchor at chest height, pull elbows back, squeeze"),
                Ex("plank-home", "Plank Hold", 3, "45 seconds", "None",
                    "Body straight, squeeze glutes, breathe", "Knee Plank", "60 seconds", "Knees on floor",
                    "Forearms on floor, straight line, no sagging"),
            ),
        ),
        W(
            "weekendGym", "Gym Full Body", Place.GYM, "40–50 mins", "Moderate-High",
            "Full body with weak-point emphasis on free weekends",
            listOf(
                Ex("squats-weekend", "Squats or Leg Press", 3, "8–10", "Barbell or leg press",
                    "Reinforce Thursday's leg work", "Goblet Squat", "12–15", "Deep range of motion",
                    "Standard squat pattern, focus on depth and control"),
                Ex("incline-db-press", "Incline Dumbbell Press", 3, "10–12", "Dumbbells + incline bench",
                    "Bench at 30–45°, good stretch at bottom", "Incline Press-Ups", "15", "Hands elevated",
                    "Press dumbbells up, lower with control"),
                Ex("seated-cable-row", "Seated Cable Row", 3, "10–12", "Cable machine",
                    "Pull to lower chest, control the negative", "Dumbbell Rows", "12 each arm", "One arm at a time",
                    "Sit tall, pull handle to lower chest, squeeze shoulder blades"),
                Ex("shoulder-press", "Shoulder Press", 3, "10", "Dumbbells or barbell",
                    "Strict form, no leg drive", "Pike Press-Ups", "10–12", "Hips high",
                    "Press overhead, lower to shoulders, core tight"),
                Ex("hammer-curls", "Hammer Curls", 2, "12", "Dumbbells",
                    "Neutral grip, no swinging", "Banded Curls", "15", "Slow tempo",
                    "Thumbs-up grip, curl to shoulders, control the negative"),
                Ex("tricep-pushdowns", "Tricep Pushdowns", 2, "12", "Cable machine",
                    "Elbows pinned, squeeze at bottom", "Diamond Press-Ups", "10–12", "Hands together",
                    "Push down to full extension, control the return"),
                Ex("core-finisher", "Hanging Leg Raises or Cable Crunches", 3, "12", "Pull-up bar or cable",
                    "Control the movement", "Dead Bugs", "15 each side", "Slower tempo",
                    "Raise legs / crunch down, pause, lower slowly"),
            ),
        ),
    )

    fun workoutEntities(now: Long): List<WorkoutEntity> = workouts.mapIndexed { i, w ->
        WorkoutEntity(w.id, w.name, w.place.name, w.duration, w.intensity, w.goal, i + 1, now)
    }

    fun exerciseEntities(): List<ExerciseEntity> = workouts.flatMap { w ->
        w.exercises.mapIndexed { i, e ->
            ExerciseEntity(
                id = e.id, workoutId = w.id, position = i, name = e.name, sets = e.sets, reps = e.reps,
                equipment = e.equipment, notes = e.notes, altName = e.altName, altReps = e.altReps,
                altNotes = e.altNotes, howTo = e.howTo,
            )
        }
    }

    fun schedule(): List<ScheduleDayEntity> = listOf(
        ScheduleDayEntity(1, DayKind.CLASS.name, "Lower Lift Class", "45–60 mins", "High", null, null, Place.GYM.name, false),
        ScheduleDayEntity(2, DayKind.WORKOUT.name, "Lower Body", "15–20 mins", "Moderate", "tuesday", null, Place.HOME.name, false),
        ScheduleDayEntity(3, DayKind.CLASS.name, "Upper Body Lift Class", "45–60 mins", "High", null, null, Place.GYM.name, false),
        ScheduleDayEntity(4, DayKind.WORKOUT.name, "Leg Day", "45–55 mins", "High", "homeLegs", "thursday", Place.GYM.name, true),
        ScheduleDayEntity(5, DayKind.REST.name, "Rest / optional walk", "—", "Low", null, null, Place.HOME.name, false),
        ScheduleDayEntity(6, DayKind.WORKOUT.name, "Full Body", "20–50 mins", "Varies", "weekendHome", "weekendGym", Place.HOME.name, false),
        ScheduleDayEntity(7, DayKind.WORKOUT.name, "Full Body", "20–50 mins", "Varies", "weekendHome", "weekendGym", Place.HOME.name, false),
    )
}
