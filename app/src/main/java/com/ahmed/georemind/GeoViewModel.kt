package com.ahmed.georemind

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ahmed.georemind.data.GeoDatabase
import com.ahmed.georemind.data.Place
import com.ahmed.georemind.data.PlaceWithCounts
import com.ahmed.georemind.data.ReminderItem
import com.ahmed.georemind.geo.GeofenceManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class GeoViewModel(app: Application) : AndroidViewModel(app) {

    private val db = GeoDatabase.get(app)
    private val context get() = getApplication<Application>()

    val places: StateFlow<List<PlaceWithCounts>> =
        combine(db.placeDao().observePlaces(), db.itemDao().observeAllPending()) { places, pending ->
            places.map { place ->
                val mine = pending.filter { it.placeId == place.id }
                PlaceWithCounts(place, mine.size, mine.firstOrNull()?.text)
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun observePlace(id: Long): Flow<Place?> = db.placeDao().observePlace(id)
    fun observeItems(placeId: Long): Flow<List<ReminderItem>> =
        db.itemDao().observeItems(placeId)

    /** Insert or update a place (+ optional first item), then (re)register its geofence. */
    fun savePlace(place: Place, firstItem: String?, onSaved: (Long) -> Unit) {
        viewModelScope.launch {
            val id = if (place.id == 0L) {
                db.placeDao().insert(place)
            } else {
                db.placeDao().update(place)
                place.id
            }
            val text = firstItem?.trim().orEmpty()
            if (text.isNotEmpty()) {
                db.itemDao().insert(ReminderItem(placeId = id, text = text))
            }
            val saved = db.placeDao().placeById(id)
            if (saved != null) {
                if (saved.isActive) GeofenceManager.register(context, saved)
                else GeofenceManager.unregister(context, saved.id)
            }
            onSaved(id)
        }
    }

    fun setPlaceActive(place: Place, active: Boolean) {
        viewModelScope.launch {
            db.placeDao().setActive(place.id, active)
            if (active) GeofenceManager.register(context, place.copy(isActive = true))
            else GeofenceManager.unregister(context, place.id)
        }
    }

    fun deletePlace(place: Place) {
        viewModelScope.launch {
            GeofenceManager.unregister(context, place.id)
            db.placeDao().delete(place)
        }
    }

    fun addItem(placeId: Long, text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            db.itemDao().insert(ReminderItem(placeId = placeId, text = clean))
        }
    }

    fun setItemDone(item: ReminderItem, done: Boolean) {
        viewModelScope.launch { db.itemDao().update(item.copy(isDone = done)) }
    }

    fun deleteItem(item: ReminderItem) {
        viewModelScope.launch { db.itemDao().delete(item) }
    }
}
