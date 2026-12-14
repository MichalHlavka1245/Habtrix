package com.example.habtrix.Data.Database

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.example.habtrix.Data.Dataclasses.Habit
import com.example.habtrix.Data.Dataclasses.HabitStats
import com.example.habtrix.Data.Dataclasses.Note
import com.example.habtrix.Data.Dataclasses.OverallUserStats
import com.example.habtrix.UI.viewmodels.HabitConfirmItem
import com.example.habtrix.UI.viewmodels.ToDoTask
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class LocalUser(
    val id: String,
    val email: String,
    val fullName: String,
    val totalElo: Int = 0,
    val currentRank: String = "Bronze 1",
    /** Lokálny hash hesla – slúži len na offline overenie, nikdy nie je odoslaný na server. */
    val passwordHash: String? = null,
    /** true = registrácia sa nepodarila zapísať do Firestore a čaká na synchronizáciu. */
    val pendingSync: Boolean = false
)

class HabtrixDatabaseHelper(context: Context) : SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    companion object {
        private const val DATABASE_NAME = "habtrix_database.db"
        // v2: tabuľka users, v3: hash hesla + príznak nesynchronizovanej registrácie
        private const val DATABASE_VERSION = 3

        // Table Habits
        private const val TABLE_HABITS = "habits"
        private const val COLUMN_HABIT_NAME = "name"
        private const val COLUMN_HABIT_TYPE = "type"
        private const val COLUMN_HABIT_ELO = "elo"
        private const val COLUMN_HABIT_PROFILE_ELO = "profile_elo_contribution"
        private const val COLUMN_HABIT_QUEST0 = "optionalquest"
        private const val COLUMN_HABIT_QUEST1 = "optionalquest1"
        private const val COLUMN_HABIT_QUEST2 = "optionalquest2"
        private const val COLUMN_HABIT_QUEST3 = "optionalquest3"
        private const val COLUMN_HABIT_QUEST4 = "optionalquest4"
        private const val COLUMN_HABIT_STREAK = "streak"
        private const val COLUMN_HABIT_LAST_CONFIRMED = "last_confirmed_date"

        // Table Notes
        private const val TABLE_NOTES = "notes"
        private const val COLUMN_NOTE_ID = "id"
        private const val COLUMN_NOTE_TITLE = "title"
        private const val COLUMN_NOTE_CONTENT = "content"
        private const val COLUMN_NOTE_TIMESTAMP = "timestamp"

        // Table ToDo Tasks
        private const val TABLE_TODO_TASKS = "todo_tasks"
        private const val COLUMN_TASK_ID = "id"
        private const val COLUMN_TASK_HABIT_NAME = "habit_name"
        private const val COLUMN_TASK_TEXT = "task_text"
        private const val COLUMN_TASK_COMPLETED = "is_completed"
        private const val COLUMN_TASK_SELECTED = "is_selected"

        // Table Habit Daily Confirms
        private const val TABLE_HABIT_CONFIRMS = "habit_confirms"
        private const val COLUMN_CONFIRM_ID = "id"
        private const val COLUMN_CONFIRM_HABIT_NAME = "habit_name"
        private const val COLUMN_CONFIRM_DATE = "date"

        // Table Elo Logs
        private const val TABLE_ELO_LOGS = "elo_logs"
        private const val COLUMN_LOG_ID = "id"
        private const val COLUMN_LOG_HABIT_NAME = "habit_name"
        private const val COLUMN_LOG_ELO_DELTA = "elo_delta"
        private const val COLUMN_LOG_TIMESTAMP = "timestamp"

        // Table Users (lokálna kópia profilu z Firestore)
        private const val TABLE_USERS = "users"
        private const val COLUMN_USER_ID = "id"
        private const val COLUMN_USER_EMAIL = "email"
        private const val COLUMN_USER_FULL_NAME = "full_name"
        private const val COLUMN_USER_ELO = "total_elo"
        private const val COLUMN_USER_RANK = "current_rank"
        private const val COLUMN_USER_PASSWORD_HASH = "password_hash"
        private const val COLUMN_USER_PENDING_SYNC = "pending_sync"

        private const val CREATE_USERS_TABLE = """
            CREATE TABLE IF NOT EXISTS $TABLE_USERS (
                $COLUMN_USER_ID TEXT PRIMARY KEY,
                $COLUMN_USER_EMAIL TEXT NOT NULL,
                $COLUMN_USER_FULL_NAME TEXT NOT NULL,
                $COLUMN_USER_ELO INTEGER DEFAULT 0,
                $COLUMN_USER_RANK TEXT DEFAULT 'Bronze 1',
                $COLUMN_USER_PASSWORD_HASH TEXT,
                $COLUMN_USER_PENDING_SYNC INTEGER DEFAULT 0
            )
        """

        /** Jednosmerný hash pre lokálne overenie – heslo sa nikdy neukladá v plain texte. */
        fun hashPassword(email: String, password: String): String {
            val input = (email.trim().lowercase() + ":" + password).toByteArray(Charsets.UTF_8)
            return MessageDigest.getInstance("SHA-256").digest(input)
                .joinToString("") { "%02x".format(it) }
        }
    }

    override fun onCreate(db: SQLiteDatabase) {
        val createHabitsTable = """
            CREATE TABLE $TABLE_HABITS (
                $COLUMN_HABIT_NAME TEXT PRIMARY KEY,
                $COLUMN_HABIT_TYPE TEXT NOT NULL,
                $COLUMN_HABIT_ELO INTEGER DEFAULT 0,
                $COLUMN_HABIT_PROFILE_ELO INTEGER DEFAULT 0,
                $COLUMN_HABIT_QUEST0 TEXT,
                $COLUMN_HABIT_QUEST1 TEXT,
                $COLUMN_HABIT_QUEST2 TEXT,
                $COLUMN_HABIT_QUEST3 TEXT,
                $COLUMN_HABIT_QUEST4 TEXT,
                $COLUMN_HABIT_STREAK INTEGER DEFAULT 0,
                $COLUMN_HABIT_LAST_CONFIRMED INTEGER DEFAULT 0
            )
        """.trimIndent()

        val createNotesTable = """
            CREATE TABLE $TABLE_NOTES (
                $COLUMN_NOTE_ID TEXT PRIMARY KEY,
                $COLUMN_NOTE_TITLE TEXT NOT NULL,
                $COLUMN_NOTE_CONTENT TEXT NOT NULL,
                $COLUMN_NOTE_TIMESTAMP INTEGER NOT NULL
            )
        """.trimIndent()

        val createTasksTable = """
            CREATE TABLE $TABLE_TODO_TASKS (
                $COLUMN_TASK_ID TEXT PRIMARY KEY,
                $COLUMN_TASK_HABIT_NAME TEXT NOT NULL,
                $COLUMN_TASK_TEXT TEXT NOT NULL,
                $COLUMN_TASK_COMPLETED INTEGER DEFAULT 0,
                $COLUMN_TASK_SELECTED INTEGER DEFAULT 0
            )
        """.trimIndent()

        val createConfirmsTable = """
            CREATE TABLE $TABLE_HABIT_CONFIRMS (
                $COLUMN_CONFIRM_ID TEXT PRIMARY KEY,
                $COLUMN_CONFIRM_HABIT_NAME TEXT NOT NULL,
                $COLUMN_CONFIRM_DATE TEXT NOT NULL
            )
        """.trimIndent()

        val createEloLogsTable = """
            CREATE TABLE $TABLE_ELO_LOGS (
                $COLUMN_LOG_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COLUMN_LOG_HABIT_NAME TEXT,
                $COLUMN_LOG_ELO_DELTA INTEGER NOT NULL,
                $COLUMN_LOG_TIMESTAMP INTEGER NOT NULL
            )
        """.trimIndent()

        db.execSQL(createHabitsTable)
        db.execSQL(createNotesTable)
        db.execSQL(createTasksTable)
        db.execSQL(createConfirmsTable)
        db.execSQL(createEloLogsTable)
        db.execSQL(CREATE_USERS_TABLE)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Nemažeme existujúce dáta – len pridávame nové stĺpce/tabuľky.
        // Kontrola existencie je nutná: ak sa upgraduje z v1 rovno na v3, CREATE_USERS_TABLE
        // už obsahuje nové stĺpce a nasledujúci ALTER by spadol na "duplicate column name".
        if (oldVersion < 2 && !tableExists(db, TABLE_USERS)) {
            db.execSQL(CREATE_USERS_TABLE)
        }
        if (!tableExists(db, TABLE_USERS)) {
            db.execSQL(CREATE_USERS_TABLE)
        }
        if (oldVersion < 3) {
            if (!columnExists(db, TABLE_USERS, COLUMN_USER_PASSWORD_HASH)) {
                db.execSQL("ALTER TABLE $TABLE_USERS ADD COLUMN $COLUMN_USER_PASSWORD_HASH TEXT")
            }
            if (!columnExists(db, TABLE_USERS, COLUMN_USER_PENDING_SYNC)) {
                db.execSQL("ALTER TABLE $TABLE_USERS ADD COLUMN $COLUMN_USER_PENDING_SYNC INTEGER DEFAULT 0")
            }
        }
    }

    private fun tableExists(db: SQLiteDatabase, name: String): Boolean {
        val cursor = db.rawQuery(
            "SELECT name FROM sqlite_master WHERE type = 'table' AND name = ?",
            arrayOf(name)
        )
        return cursor.use { it.moveToFirst() }
    }

    private fun columnExists(db: SQLiteDatabase, table: String, column: String): Boolean {
        val cursor = db.rawQuery("PRAGMA table_info($table)", null)
        return cursor.use {
            val nameIndex = it.getColumnIndex("name")
            if (nameIndex < 0) return@use false
            while (it.moveToNext()) {
                if (it.getString(nameIndex) == column) return@use true
            }
            false
        }
    }

    // =========================================================================
    // USER OPERATIONS (lokálna kópia profilu)
    // =========================================================================

    fun saveUser(user: LocalUser) {
        val values = ContentValues().apply {
            put(COLUMN_USER_ID, user.id)
            put(COLUMN_USER_EMAIL, user.email.trim())
            put(COLUMN_USER_FULL_NAME, user.fullName)
            put(COLUMN_USER_ELO, user.totalElo)
            put(COLUMN_USER_RANK, user.currentRank)
            put(COLUMN_USER_PASSWORD_HASH, user.passwordHash)
            put(COLUMN_USER_PENDING_SYNC, if (user.pendingSync) 1 else 0)
        }
        writableDatabase.insertWithOnConflict(
            TABLE_USERS, null, values, SQLiteDatabase.CONFLICT_REPLACE
        )
    }

    fun getLocalUser(): LocalUser? {
        val cursor = readableDatabase.query(TABLE_USERS, null, null, null, null, null, null)
        return cursor.use { it.toLocalUser() }
    }

    fun findLocalUserByEmail(email: String): LocalUser? {
        val cursor = readableDatabase.query(
            TABLE_USERS,
            null,
            "LOWER($COLUMN_USER_EMAIL) = ?",
            arrayOf(email.trim().lowercase()),
            null, null, null
        )
        return cursor.use { it.toLocalUser() }
    }

    /** Overenie registrácie/prihlásenia z lokálnej DB, keď Firestore/backend nie je dostupný. */
    fun verifyLocalCredentials(email: String, password: String): LocalUser? {
        val user = findLocalUserByEmail(email) ?: return null
        val expectedHash = hashPassword(email, password)
        return if (user.passwordHash == expectedHash) user else null
    }

    private fun android.database.Cursor.toLocalUser(): LocalUser? {
        if (!moveToFirst()) return null
        fun stringOrNull(name: String): String? {
            val index = getColumnIndex(name)
            return if (index >= 0 && !isNull(index)) getString(index) else null
        }
        fun intOr(name: String, default: Int): Int {
            val index = getColumnIndex(name)
            return if (index >= 0 && !isNull(index)) getInt(index) else default
        }
        return LocalUser(
            id = stringOrNull(COLUMN_USER_ID) ?: return null,
            email = stringOrNull(COLUMN_USER_EMAIL) ?: return null,
            fullName = stringOrNull(COLUMN_USER_FULL_NAME) ?: "",
            totalElo = intOr(COLUMN_USER_ELO, 0),
            currentRank = stringOrNull(COLUMN_USER_RANK) ?: "Bronze 1",
            passwordHash = stringOrNull(COLUMN_USER_PASSWORD_HASH),
            pendingSync = intOr(COLUMN_USER_PENDING_SYNC, 0) == 1
        )
    }

    // =========================================================================
    // HABITS OPERATIONS
    // =========================================================================

    fun getAllHabits(): List<Habit> {
        val habitsList = mutableListOf<Habit>()
        val db = readableDatabase
        val cursor = db.rawQuery("SELECT * FROM $TABLE_HABITS", null)
        if (cursor.moveToFirst()) {
            do {
                val habit = Habit(
                    name = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_HABIT_NAME)),
                    type = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_HABIT_TYPE)),
                    elo = cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_HABIT_ELO)),
                    profileEloContribution = cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_HABIT_PROFILE_ELO)),
                    optionalquest = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_HABIT_QUEST0)),
                    optionalquest1 = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_HABIT_QUEST1)),
                    optionalquest2 = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_HABIT_QUEST2)),
                    optionalquest3 = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_HABIT_QUEST3)),
                    optionalquest4 = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_HABIT_QUEST4))
                )
                habitsList.add(habit)
            } while (cursor.moveToNext())
        }
        cursor.close()
        return habitsList
    }

    fun addHabit(name: String, tasks: List<String>, type: String): Habit {
        val q0 = tasks.getOrNull(0)
        val q1 = tasks.getOrNull(1)
        val q2 = tasks.getOrNull(2)
        val q3 = tasks.getOrNull(3)
        val q4 = tasks.getOrNull(4)

        val newHabit = Habit(
            name = name,
            type = type,
            elo = 0,
            profileEloContribution = 0,
            optionalquest = q0,
            optionalquest1 = q1,
            optionalquest2 = q2,
            optionalquest3 = q3,
            optionalquest4 = q4
        )

        val db = writableDatabase
        db.beginTransaction()
        try {
            val values = ContentValues().apply {
                put(COLUMN_HABIT_NAME, newHabit.name)
                put(COLUMN_HABIT_TYPE, newHabit.type)
                put(COLUMN_HABIT_ELO, newHabit.elo)
                put(COLUMN_HABIT_PROFILE_ELO, newHabit.profileEloContribution)
                put(COLUMN_HABIT_QUEST0, newHabit.optionalquest)
                put(COLUMN_HABIT_QUEST1, newHabit.optionalquest1)
                put(COLUMN_HABIT_QUEST2, newHabit.optionalquest2)
                put(COLUMN_HABIT_QUEST3, newHabit.optionalquest3)
                put(COLUMN_HABIT_QUEST4, newHabit.optionalquest4)
                put(COLUMN_HABIT_STREAK, 0)
                put(COLUMN_HABIT_LAST_CONFIRMED, 0L)
            }
            db.insertWithOnConflict(TABLE_HABITS, null, values, SQLiteDatabase.CONFLICT_REPLACE)

            // Insert initial ToDo tasks into database
            tasks.forEach { taskText ->
                if (taskText.isNotBlank()) {
                    val taskValues = ContentValues().apply {
                        put(COLUMN_TASK_ID, UUID.randomUUID().toString())
                        put(COLUMN_TASK_HABIT_NAME, name)
                        put(COLUMN_TASK_TEXT, taskText)
                        put(COLUMN_TASK_COMPLETED, 0)
                        put(COLUMN_TASK_SELECTED, 0)
                    }
                    db.insert(TABLE_TODO_TASKS, null, taskValues)
                }
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        return newHabit
    }

    // =========================================================================
    // TODO TASKS & CONFIRMS
    // =========================================================================

    fun getUncompletedToDoTasks(): List<ToDoTask> {
        val taskList = mutableListOf<ToDoTask>()
        val db = readableDatabase
        val cursor = db.rawQuery("SELECT * FROM $TABLE_TODO_TASKS WHERE $COLUMN_TASK_COMPLETED = 0", null)
        if (cursor.moveToFirst()) {
            do {
                taskList.add(
                    ToDoTask(
                        id = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_TASK_ID)),
                        habitId = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_TASK_HABIT_NAME)),
                        habitName = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_TASK_HABIT_NAME)),
                        taskText = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_TASK_TEXT)),
                        isCompleted = false,
                        isSelected = cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_TASK_SELECTED)) == 1
                    )
                )
            } while (cursor.moveToNext())
        }
        cursor.close()
        return taskList
    }

    fun toggleTaskSelection(taskId: String) {
        val db = writableDatabase
        db.execSQL("UPDATE $TABLE_TODO_TASKS SET $COLUMN_TASK_SELECTED = CASE WHEN $COLUMN_TASK_SELECTED = 1 THEN 0 ELSE 1 END WHERE $COLUMN_TASK_ID = ?", arrayOf(taskId))
    }

    fun confirmSelectedTasks(): Int {
        val db = writableDatabase
        val selectedCursor = db.rawQuery("SELECT * FROM $TABLE_TODO_TASKS WHERE $COLUMN_TASK_SELECTED = 1 AND $COLUMN_TASK_COMPLETED = 0", null)
        val selectedCount = selectedCursor.count
        if (selectedCount == 0) {
            selectedCursor.close()
            return 0
        }

        val allHabitsCount = getAllHabits().size.coerceAtLeast(1)
        val eloGain = selectedCount * 100
        val profileContributionPerTask = 100 / allHabitsCount

        db.beginTransaction()
        try {
            if (selectedCursor.moveToFirst()) {
                do {
                    val habitName = selectedCursor.getString(selectedCursor.getColumnIndexOrThrow(COLUMN_TASK_HABIT_NAME))
                    val taskId = selectedCursor.getString(selectedCursor.getColumnIndexOrThrow(COLUMN_TASK_ID))

                    // Mark task completed
                    db.execSQL("UPDATE $TABLE_TODO_TASKS SET $COLUMN_TASK_COMPLETED = 1, $COLUMN_TASK_SELECTED = 0 WHERE $COLUMN_TASK_ID = ?", arrayOf(taskId))

                    // Increase habit Elo
                    db.execSQL("UPDATE $TABLE_HABITS SET $COLUMN_HABIT_ELO = $COLUMN_HABIT_ELO + 100, $COLUMN_HABIT_PROFILE_ELO = $COLUMN_HABIT_PROFILE_ELO + $profileContributionPerTask WHERE $COLUMN_HABIT_NAME = ?", arrayOf(habitName))

                    // Log Elo gain
                    logEloGain(db, habitName, 100)
                } while (selectedCursor.moveToNext())
            }
            db.setTransactionSuccessful()
        } finally {
            selectedCursor.close()
            db.endTransaction()
        }
        return eloGain
    }

    fun getHabitConfirmItems(): List<HabitConfirmItem> {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val habits = getAllHabits()
        val db = readableDatabase

        return habits.map { habit ->
            val cursor = db.rawQuery(
                "SELECT COUNT(*) FROM $TABLE_HABIT_CONFIRMS WHERE $COLUMN_CONFIRM_HABIT_NAME = ? AND $COLUMN_CONFIRM_DATE = ?",
                arrayOf(habit.name, today)
            )
            var isConfirmed = false
            if (cursor.moveToFirst()) {
                isConfirmed = cursor.getInt(0) > 0
            }
            cursor.close()

            HabitConfirmItem(
                id = habit.name,
                habitName = habit.name,
                type = habit.type,
                isConfirmedToday = isConfirmed
            )
        }
    }

    fun confirmHabitDaily(habitName: String): Int {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val db = writableDatabase

        val cursor = db.rawQuery(
            "SELECT COUNT(*) FROM $TABLE_HABIT_CONFIRMS WHERE $COLUMN_CONFIRM_HABIT_NAME = ? AND $COLUMN_CONFIRM_DATE = ?",
            arrayOf(habitName, today)
        )
        var alreadyConfirmed = false
        if (cursor.moveToFirst()) {
            alreadyConfirmed = cursor.getInt(0) > 0
        }
        cursor.close()

        if (alreadyConfirmed) return 0

        val allHabitsCount = getAllHabits().size.coerceAtLeast(1)
        val profileContribution = 100 / allHabitsCount

        db.beginTransaction()
        try {
            val confirmValues = ContentValues().apply {
                put(COLUMN_CONFIRM_ID, UUID.randomUUID().toString())
                put(COLUMN_CONFIRM_HABIT_NAME, habitName)
                put(COLUMN_CONFIRM_DATE, today)
            }
            db.insert(TABLE_HABIT_CONFIRMS, null, confirmValues)

            val now = System.currentTimeMillis()
            db.execSQL(
                "UPDATE $TABLE_HABITS SET $COLUMN_HABIT_ELO = $COLUMN_HABIT_ELO + 100, $COLUMN_HABIT_PROFILE_ELO = $COLUMN_HABIT_PROFILE_ELO + $profileContribution, $COLUMN_HABIT_STREAK = $COLUMN_HABIT_STREAK + 1, $COLUMN_HABIT_LAST_CONFIRMED = ? WHERE $COLUMN_HABIT_NAME = ?",
                arrayOf<String>(now.toString(), habitName)
            )

            logEloGain(db, habitName, 100)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        return 100
    }

    /** Všetky potvrdené návyky pre odoslanie do Firestore (endpoint je idempotentný). */
    fun getSyncConfirms(): List<com.example.habtrix.Network.SyncConfirmData> {
        val result = mutableListOf<com.example.habtrix.Network.SyncConfirmData>()
        val cursor = readableDatabase.query(
            TABLE_HABIT_CONFIRMS,
            arrayOf(COLUMN_CONFIRM_HABIT_NAME, COLUMN_CONFIRM_DATE),
            null, null, null, null, null
        )
        cursor.use {
            if (it.moveToFirst()) {
                do {
                    result.add(
                        com.example.habtrix.Network.SyncConfirmData(
                            habitName = it.getString(it.getColumnIndexOrThrow(COLUMN_CONFIRM_HABIT_NAME)),
                            date = it.getString(it.getColumnIndexOrThrow(COLUMN_CONFIRM_DATE)),
                            eloEarned = 100
                        )
                    )
                } while (it.moveToNext())
            }
        }
        return result
    }

    // =========================================================================
    // NOTES OPERATIONS
    // =========================================================================

    fun getAllNotes(): List<Note> {
        val notesList = mutableListOf<Note>()
        val db = readableDatabase
        val cursor = db.rawQuery("SELECT * FROM $TABLE_NOTES ORDER BY $COLUMN_NOTE_TIMESTAMP DESC", null)
        if (cursor.moveToFirst()) {
            do {
                notesList.add(
                    Note(
                        id = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_NOTE_ID)),
                        title = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_NOTE_TITLE)),
                        content = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_NOTE_CONTENT)),
                        timestamp = cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_NOTE_TIMESTAMP))
                    )
                )
            } while (cursor.moveToNext())
        }
        cursor.close()
        return notesList
    }

    fun addNote(title: String, content: String) {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COLUMN_NOTE_ID, UUID.randomUUID().toString())
            put(COLUMN_NOTE_TITLE, title)
            put(COLUMN_NOTE_CONTENT, content)
            put(COLUMN_NOTE_TIMESTAMP, System.currentTimeMillis())
        }
        db.insert(TABLE_NOTES, null, values)
    }

    fun updateNote(id: String, title: String, content: String) {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COLUMN_NOTE_TITLE, title)
            put(COLUMN_NOTE_CONTENT, content)
            put(COLUMN_NOTE_TIMESTAMP, System.currentTimeMillis())
        }
        db.update(TABLE_NOTES, values, "$COLUMN_NOTE_ID = ?", arrayOf(id))
    }

    fun deleteNote(id: String) {
        val db = writableDatabase
        db.delete(TABLE_NOTES, "$COLUMN_NOTE_ID = ?", arrayOf(id))
    }

    // =========================================================================
    // STATS & ELO LOGS
    // =========================================================================

    private fun logEloGain(db: SQLiteDatabase, habitName: String?, delta: Int) {
        val values = ContentValues().apply {
            put(COLUMN_LOG_HABIT_NAME, habitName)
            put(COLUMN_LOG_ELO_DELTA, delta)
            put(COLUMN_LOG_TIMESTAMP, System.currentTimeMillis())
        }
        db.insert(TABLE_ELO_LOGS, null, values)
    }

    fun getOverallStats(): OverallUserStats {
        val habits = getAllHabits()
        val totalElo = habits.sumOf { it.profileEloContribution }

        val db = readableDatabase
        val now = System.currentTimeMillis()
        val weekAgo = now - 7 * 24 * 60 * 60 * 1000L
        val monthAgo = now - 30 * 24 * 60 * 60 * 1000L

        var weekGain = 0
        var monthGain = 0

        val weekCursor = db.rawQuery("SELECT SUM($COLUMN_LOG_ELO_DELTA) FROM $TABLE_ELO_LOGS WHERE $COLUMN_LOG_TIMESTAMP >= ?", arrayOf(weekAgo.toString()))
        if (weekCursor.moveToFirst()) {
            weekGain = weekCursor.getInt(0)
        }
        weekCursor.close()

        val monthCursor = db.rawQuery("SELECT SUM($COLUMN_LOG_ELO_DELTA) FROM $TABLE_ELO_LOGS WHERE $COLUMN_LOG_TIMESTAMP >= ?", arrayOf(monthAgo.toString()))
        if (monthCursor.moveToFirst()) {
            monthGain = monthCursor.getInt(0)
        }
        monthCursor.close()

        val habitStatsList = habits.map { habit ->
            var hWeekGain = 0
            var hMonthGain = 0

            val hwCursor = db.rawQuery("SELECT SUM($COLUMN_LOG_ELO_DELTA) FROM $TABLE_ELO_LOGS WHERE $COLUMN_LOG_HABIT_NAME = ? AND $COLUMN_LOG_TIMESTAMP >= ?", arrayOf(habit.name, weekAgo.toString()))
            if (hwCursor.moveToFirst()) hWeekGain = hwCursor.getInt(0)
            hwCursor.close()

            val hmCursor = db.rawQuery("SELECT SUM($COLUMN_LOG_ELO_DELTA) FROM $TABLE_ELO_LOGS WHERE $COLUMN_LOG_HABIT_NAME = ? AND $COLUMN_LOG_TIMESTAMP >= ?", arrayOf(habit.name, monthAgo.toString()))
            if (hmCursor.moveToFirst()) hMonthGain = hmCursor.getInt(0)
            hmCursor.close()

            HabitStats(
                habitName = habit.name,
                type = habit.type,
                currentElo = habit.elo,
                eloGainWeek = hWeekGain,
                eloGainMonth = hMonthGain,
                dailyStreak = getHabitStreak(db, habit.name)
            )
        }

        val overallStreak = habitStatsList.map { it.dailyStreak }.maxOrNull() ?: 0

        return OverallUserStats(
            totalElo = totalElo,
            eloGainWeek = weekGain,
            eloGainMonth = monthGain,
            dailyStreak = overallStreak,
            habitStatsList = habitStatsList
        )
    }

    private fun getHabitStreak(db: SQLiteDatabase, habitName: String): Int {
        val cursor = db.rawQuery("SELECT $COLUMN_HABIT_STREAK FROM $TABLE_HABITS WHERE $COLUMN_HABIT_NAME = ?", arrayOf(habitName))
        var streak = 0
        if (cursor.moveToFirst()) {
            streak = cursor.getInt(0)
        }
        cursor.close()
        return streak
    }
}
