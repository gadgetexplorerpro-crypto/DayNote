package com.example.ui.screens

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.billing.BillingPlanOffer
import com.example.billing.BillingUiState
import com.example.ui.components.*

@Composable
fun DayNoteProScreen(
    billingState: BillingUiState,
    onConnectBilling: () -> Unit,
    onPurchasePlan: (Activity, BillingPlanOffer) -> Unit,
    onRestorePurchases: () -> Unit,
    onManageSubscription: () -> Unit,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity

    LaunchedEffect(Unit) {
        onConnectBilling()
    }

    Scaffold(
        topBar = {
            DayNoteTopBar(
                title = "DayNote Pro",
                subtitle = "Crafted for lifelong journaling",
                onNavigateBack = onNavigateBack
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Current Entitlement Card
            item {
                StaggeredEntrance(index = 0) {
                    EditorialCard(
                        containerColor = if (billingState.isProEntitled) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(
                            if (billingState.isProEntitled) Icons.Outlined.Verified else Icons.Outlined.WorkspacePremium,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                        Column {
                            Text(
                                if (billingState.isProEntitled) "DayNote Pro Active" else "DayNote Free Plan",
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                if (billingState.isProEntitled) "Active entitlement: ${billingState.activeProductId}"
                                else "Upgrade anytime through Google Play Billing.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (!billingState.statusMessage.isNullOrBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(billingState.statusMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    }
                    if (!billingState.errorMessage.isNullOrBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(billingState.errorMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                }
                }
            }

            // Free vs DayNote Pro Comparison
            item {
                EditorialCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Included in Free", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(6.dp))
                    listOf(
                        "Basic journal entries, daily prompts & notes",
                        "Mood tracker, interactive calendar & basic habits",
                        "Standard editorial themes (Minimal, Warm Paper, Lavender)"
                    ).forEach { feat ->
                        Text("• $feat", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(vertical = 2.dp))
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
                    Text("Unlock with DayNote Pro", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(8.dp))
                    listOf(
                        "Unlimited journal entries & unlimited memory albums",
                        "Advanced themes (Midnight, Nature, Classic Notebook)",
                        "PDF journal export & advanced backup & restore",
                        "Full habit tracker, advanced goals & detailed statistics",
                        "Custom journal templates, advanced search filters & privacy controls"
                    ).forEach { feat ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(vertical = 3.dp)
                        ) {
                            Icon(Icons.Outlined.CheckCircle, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                            Text(feat, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            // Subscription & Lifetime Plan Cards
            item {
                EditorialSectionHeader(title = "Choose Your Plan")
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    billingState.plans.forEach { offer ->
                        EditorialCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(offer.title, style = MaterialTheme.typography.titleMedium)
                                    Text(offer.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(Modifier.height(4.dp))
                                    Text(offer.formattedPrice, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                }
                                Button(
                                    enabled = activity != null && !billingState.isProEntitled,
                                    onClick = { if (activity != null) onPurchasePlan(activity, offer) },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("purchase_${offer.productId}")
                                ) {
                                    Text(if (billingState.isProEntitled) "Active" else "Select")
                                }
                            }
                        }
                    }
                }
            }

            // Restore & Subscription Management
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onRestorePurchases,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("restore_purchases_btn"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Restore Purchases")
                    }
                    OutlinedButton(
                        onClick = onManageSubscription,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("manage_subscription_btn"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Manage in Play")
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "Subscriptions are processed and verified securely through Google Play Billing. Renewals and cancellations are managed in your Google Play account.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
