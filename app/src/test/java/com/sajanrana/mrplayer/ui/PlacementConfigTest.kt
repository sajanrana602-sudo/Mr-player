package com.sajanrana.mrplayer.ui

import com.sajanrana.mrplayer.data.repository.FileFieldConfig
import com.sajanrana.mrplayer.data.repository.FolderFieldConfig
import com.sajanrana.mrplayer.data.repository.ViewConfig
import org.junit.Assert.assertEquals
import org.junit.Test

class PlacementConfigTest {
    @Test
    fun file_field_masks_round_trip() {
        val keys = setOf("name", "duration", "size", "resolution")
        val config = FileFieldConfig.from(keys)
        assertEquals(keys, FileFieldConfig.keys(config))
    }

    @Test
    fun folder_field_masks_round_trip() {
        val keys = setOf("name", "itemCount", "size", "path")
        val config = FolderFieldConfig.from(keys)
        assertEquals(keys, FolderFieldConfig.keys(config))
    }

    @Test
    fun view_config_defaults_are_stable() {
        val config = ViewConfig()
        assertEquals("GRID", config.viewMode)
        assertEquals("TITLE", config.sortOrder)
        assertEquals(FileFieldConfig.ALL, config.fileFields.mask)
        assertEquals(FolderFieldConfig.ALL, config.folderFields.mask)
    }
}
