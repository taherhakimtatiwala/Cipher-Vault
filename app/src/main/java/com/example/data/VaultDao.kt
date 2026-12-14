package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface VaultDao {
    @Query("SELECT * FROM vaults ORDER BY createdAt ASC")
    fun getAllVaultsFlow(): Flow<List<VaultEntity>>

    @Query("SELECT * FROM vaults ORDER BY createdAt ASC")
    suspend fun getAllVaults(): List<VaultEntity>

    @Query("SELECT * FROM vaults WHERE vaultId = :vaultId LIMIT 1")
    suspend fun getVaultById(vaultId: String): VaultEntity?

    @Query("SELECT * FROM vaults WHERE isBiometricAllowed = 1 LIMIT 1")
    suspend fun getBiometricEnabledVault(): VaultEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVault(vault: VaultEntity)

    @Update
    suspend fun updateVault(vault: VaultEntity)

    @Delete
    suspend fun deleteVault(vault: VaultEntity)
}
