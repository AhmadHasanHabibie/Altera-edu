package altera.edu.app.data.profile

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.profileDataStore by preferencesDataStore(name = "altera_profile")

data class UserProfile(
    val name: String = "",
    val targetCampus: String = "",
    val targetScore: String = "",
    val motivation: String = "",
    val photoPath: String = "",
) {
    val hasName: Boolean get() = name.isNotBlank()
    val hasAnyData: Boolean get() = name.isNotBlank() || targetCampus.isNotBlank() || targetScore.isNotBlank() || motivation.isNotBlank() || photoPath.isNotBlank()
}

@Singleton
class ProfileStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val keyName = stringPreferencesKey("name")
    private val keyCampus = stringPreferencesKey("target_campus")
    private val keyScore = stringPreferencesKey("target_score")
    private val keyMotivation = stringPreferencesKey("motivation")
    private val keyPhoto = stringPreferencesKey("photo_path")

    val profileFlow: Flow<UserProfile> = context.profileDataStore.data.map { p ->
        UserProfile(
            name = p[keyName].orEmpty(),
            targetCampus = p[keyCampus].orEmpty(),
            targetScore = p[keyScore].orEmpty(),
            motivation = p[keyMotivation].orEmpty(),
            photoPath = p[keyPhoto].orEmpty(),
        )
    }

    suspend fun save(profile: UserProfile) {
        context.profileDataStore.edit { p ->
            p[keyName] = profile.name.trim()
            p[keyCampus] = profile.targetCampus.trim()
            p[keyScore] = profile.targetScore.trim()
            p[keyMotivation] = profile.motivation.trim()
            p[keyPhoto] = profile.photoPath.trim()
        }
    }

    suspend fun updatePhoto(photoPath: String) {
        context.profileDataStore.edit { p -> p[keyPhoto] = photoPath.trim() }
    }
}
