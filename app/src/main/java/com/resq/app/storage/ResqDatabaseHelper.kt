package com.resq.app.storage

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

internal class ResqDatabaseHelper(context: Context, name: String = DatabaseContract.NAME) :
    SQLiteOpenHelper(context.applicationContext, name, null, DatabaseContract.VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(DatabaseContract.CREATE_MESSAGES)
        db.execSQL(DatabaseContract.CREATE_HISTORY_INDEX)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Version one has no predecessor. Add ordered migration steps here
        // before increasing VERSION. Throwing rolls back the helper transaction.
        error("No RESQ migration from $oldVersion to $newVersion")
    }
}
