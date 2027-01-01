package com.noir.habittracker.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.DirectionsBike
import androidx.compose.material.icons.automirrored.outlined.DirectionsRun
import androidx.compose.material.icons.automirrored.outlined.DirectionsWalk
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Coffee
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.FlightTakeoff
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Landscape
import androidx.compose.material.icons.outlined.LaptopMac
import androidx.compose.material.icons.outlined.LocalBar
import androidx.compose.material.icons.outlined.LocalLaundryService
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.Park
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.PhonelinkErase
import androidx.compose.material.icons.outlined.Pool
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.Shower
import androidx.compose.material.icons.outlined.SmokeFree
import androidx.compose.material.icons.outlined.SoupKitchen
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.SportsMma
import androidx.compose.material.icons.outlined.SportsSoccer
import androidx.compose.material.icons.outlined.SportsTennis
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material.icons.outlined.Anchor
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.Diamond
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Hearing
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material.icons.outlined.SentimentSatisfied
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.VolunteerActivism
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.ui.graphics.vector.ImageVector
import com.noir.habittracker.domain.model.HabitIcon

/** 56 crisp, resolution-independent outlined vector icons. */
fun HabitIcon.toImageVector(): ImageVector = when (this) {
    HabitIcon.WORKOUT -> Icons.Outlined.FitnessCenter
    HabitIcon.RUN -> Icons.AutoMirrored.Outlined.DirectionsRun
    HabitIcon.WALK -> Icons.AutoMirrored.Outlined.DirectionsWalk
    HabitIcon.BIKE -> Icons.AutoMirrored.Outlined.DirectionsBike
    HabitIcon.SWIM -> Icons.Outlined.Pool
    HabitIcon.HIKE -> Icons.Outlined.Landscape
    HabitIcon.STRETCH -> Icons.Outlined.Spa
    HabitIcon.SPORTS -> Icons.Outlined.SportsSoccer
    HabitIcon.TENNIS -> Icons.Outlined.SportsTennis
    HabitIcon.MARTIAL -> Icons.Outlined.SportsMma

    HabitIcon.NUTRITION -> Icons.Outlined.Restaurant
    HabitIcon.WATER -> Icons.Outlined.WaterDrop
    HabitIcon.COFFEE -> Icons.Outlined.Coffee
    HabitIcon.APPLE -> Icons.Outlined.Eco
    HabitIcon.SLEEP -> Icons.Outlined.Bedtime
    HabitIcon.HEART -> Icons.Outlined.FavoriteBorder
    HabitIcon.MEDS -> Icons.Outlined.Medication
    HabitIcon.NO_SMOKE -> Icons.Outlined.SmokeFree
    HabitIcon.NO_ALCOHOL -> Icons.Outlined.LocalBar
    HabitIcon.SHOWER -> Icons.Outlined.Shower

    HabitIcon.BOOK -> Icons.Outlined.AutoStories
    HabitIcon.SCHOOL -> Icons.Outlined.School
    HabitIcon.CODE -> Icons.Outlined.Code
    HabitIcon.JOURNAL -> Icons.Outlined.EditNote
    HabitIcon.MEDITATE -> Icons.Outlined.SelfImprovement
    HabitIcon.BRAIN -> Icons.Outlined.Psychology
    HabitIcon.LANGUAGE -> Icons.Outlined.Translate
    HabitIcon.MUSIC -> Icons.Outlined.MusicNote
    HabitIcon.ART -> Icons.Outlined.Brush
    HabitIcon.CAMERA -> Icons.Outlined.CameraAlt
    HabitIcon.HEADPHONES -> Icons.Outlined.Headphones

    HabitIcon.WORK -> Icons.Outlined.WorkOutline
    HabitIcon.TIMER -> Icons.Outlined.Timer
    HabitIcon.CALENDAR -> Icons.Outlined.CalendarToday
    HabitIcon.TARGET -> Icons.Outlined.TrackChanges
    HabitIcon.BOLT -> Icons.Outlined.Bolt
    HabitIcon.WALLET -> Icons.Outlined.AccountBalanceWallet
    HabitIcon.SAVINGS -> Icons.Outlined.Savings
    HabitIcon.TRENDING -> Icons.AutoMirrored.Outlined.TrendingUp
    HabitIcon.EMAIL -> Icons.Outlined.Email
    HabitIcon.CHECKLIST -> Icons.Outlined.CheckBox
    HabitIcon.LAPTOP -> Icons.Outlined.LaptopMac

    HabitIcon.SUN -> Icons.Outlined.WbSunny
    HabitIcon.MOON -> Icons.Outlined.NightsStay
    HabitIcon.NO_PHONE -> Icons.Outlined.PhonelinkErase
    HabitIcon.HOME -> Icons.Outlined.Home
    HabitIcon.CLEAN -> Icons.Outlined.CleaningServices
    HabitIcon.LAUNDRY -> Icons.Outlined.LocalLaundryService
    HabitIcon.COOK -> Icons.Outlined.SoupKitchen
    HabitIcon.PLANT -> Icons.Outlined.Park
    HabitIcon.PET -> Icons.Outlined.Pets
    HabitIcon.CAR -> Icons.Outlined.DirectionsCar
    HabitIcon.FLIGHT -> Icons.Outlined.FlightTakeoff
    HabitIcon.FAMILY -> Icons.Outlined.Groups
    HabitIcon.STAR -> Icons.Outlined.StarOutline
    HabitIcon.CHECK -> Icons.Outlined.CheckCircle

    HabitIcon.TROPHY -> Icons.Outlined.EmojiEvents
    HabitIcon.FIRE -> Icons.Outlined.LocalFireDepartment
    HabitIcon.MEDAL -> Icons.Outlined.WorkspacePremium
    HabitIcon.CROWN -> Icons.Outlined.WorkspacePremium
    HabitIcon.DIAMOND -> Icons.Outlined.Diamond
    HabitIcon.ROCKET -> Icons.Outlined.RocketLaunch
    HabitIcon.SHIELD -> Icons.Outlined.Shield
    HabitIcon.COMPASS -> Icons.Outlined.Explore
    HabitIcon.HOURGLASS -> Icons.Outlined.HourglassEmpty
    HabitIcon.FLAG -> Icons.Outlined.Flag
    HabitIcon.LIGHTBULB -> Icons.Outlined.Lightbulb
    HabitIcon.GIFT -> Icons.Outlined.CardGiftcard
    HabitIcon.PUZZLE -> Icons.Outlined.Extension
    HabitIcon.SMILE -> Icons.Outlined.SentimentSatisfied
    HabitIcon.ANCHOR -> Icons.Outlined.Anchor
    HabitIcon.HEARING -> Icons.Outlined.Hearing
    HabitIcon.MIC -> Icons.Outlined.Mic
    HabitIcon.KEY -> Icons.Outlined.Key
    HabitIcon.BOOKMARK -> Icons.Outlined.BookmarkBorder
    HabitIcon.SPEED -> Icons.Outlined.Speed
    HabitIcon.SPARKLE -> Icons.Outlined.AutoAwesome
    HabitIcon.BUILD -> Icons.Outlined.Build
    HabitIcon.PALETTE -> Icons.Outlined.Palette
    HabitIcon.VOLUNTEER -> Icons.Outlined.VolunteerActivism
}
