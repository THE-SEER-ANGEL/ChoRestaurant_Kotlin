package com.chillrestaurant.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.chillrestaurant.app.ui.theme.StatusCancelledBg
import com.chillrestaurant.app.ui.theme.StatusCancelledText
import com.chillrestaurant.app.ui.theme.StatusDeliveryBg
import com.chillrestaurant.app.ui.theme.StatusDeliveryText
import com.chillrestaurant.app.ui.theme.StatusPendingBg
import com.chillrestaurant.app.ui.theme.StatusPendingText
import com.chillrestaurant.app.ui.theme.StatusPreparingBg
import com.chillrestaurant.app.ui.theme.StatusPreparingText
import com.chillrestaurant.app.ui.theme.StatusReadyBg
import com.chillrestaurant.app.ui.theme.StatusReadyText

/**
 * Branded loading indicator with an informative message.
 */
@Composable
fun ChillLoadingView(
    message: String = "Preparing fresh menu items...",
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CircularProgressIndicator(
            color = MaterialTheme.colorScheme.primary,
            strokeWidth = 3.dp,
            modifier = Modifier.size(44.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

/**
 * Reusable Empty State view for empty search results, empty carts, or no past orders.
 */
@Composable
fun ChillEmptyStateView(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Default.RestaurantMenu,
    actionText: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp)
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (actionText != null && onActionClick != null) {
            Spacer(modifier = Modifier.height(20.dp))
            ChillPrimaryButton(
                text = actionText,
                onClick = onActionClick
            )
        }
    }
}

/**
 * Reusable Error State view with a retry button.
 */
@Composable
fun ChillErrorStateView(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(68.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.errorContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.ErrorOutline,
                contentDescription = "Error",
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(34.dp)
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Something went wrong",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(20.dp))
        ChillPrimaryButton(
            text = "Try Again",
            onClick = onRetry
        )
    }
}

/**
 * Semantic color-coded status badge for the 8 order lifecycle statuses.
 */
@Composable
fun OrderStatusBadge(
    status: String,
    modifier: Modifier = Modifier
) {
    val (bgColor, textColor, displayLabel) = when (status.uppercase()) {
        "PENDING" -> Triple(StatusPendingBg, StatusPendingText, "Pending")
        "CONFIRMED" -> Triple(StatusPreparingBg, StatusPreparingText, "Confirmed")
        "PREPARING" -> Triple(StatusPreparingBg, StatusPreparingText, "Preparing")
        "READY" -> Triple(StatusReadyBg, StatusReadyText, "Ready for Pickup")
        "ASSIGNED" -> Triple(StatusDeliveryBg, StatusDeliveryText, "Rider Assigned")
        "PICKED_UP" -> Triple(StatusDeliveryBg, StatusDeliveryText, "Out for Delivery")
        "DELIVERED" -> Triple(StatusReadyBg, StatusReadyText, "Delivered")
        "CANCELLED" -> Triple(StatusCancelledBg, StatusCancelledText, "Cancelled")
        else -> Triple(StatusPendingBg, StatusPendingText, status)
    }

    Surface(
        modifier = modifier,
        color = bgColor,
        shape = RoundedCornerShape(50)
    ) {
        Text(
            text = displayLabel,
            color = textColor,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
        )
    }
}
