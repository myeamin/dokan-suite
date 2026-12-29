package com.dokansuite.app

import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.dokansuite.app.data.DokanDatabase
import com.dokansuite.app.data.MIGRATION_2_3
import com.dokansuite.app.data.MIGRATION_3_4
import com.dokansuite.app.data.MIGRATION_4_5
import com.dokansuite.app.data.MIGRATION_5_6
import com.dokansuite.app.data.MIGRATION_6_7
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MigrationTest {

    private val testDbName = "migration-test-db"

    @get:Rule
    val helper: MigrationTestHelper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        DokanDatabase::class.java,
        emptyList(),
        FrameworkSQLiteOpenHelperFactory()
    )

    @Test
    fun testMigrateAllVersions() {
        helper.createDatabase(testDbName, 2).apply {
            close()
        }

        helper.runMigrationsAndValidate(
            testDbName,
            7,
            true,
            MIGRATION_2_3,
            MIGRATION_3_4,
            MIGRATION_4_5,
            MIGRATION_5_6,
            MIGRATION_6_7
        )
    }
}
