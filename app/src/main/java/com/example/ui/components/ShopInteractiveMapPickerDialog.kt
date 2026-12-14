package com.example.ui.components

import android.annotation.SuppressLint
import android.content.Context
import android.location.Geocoder
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.BusinessLocationHelper
import com.example.ui.theme.RoyalMaroon
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * Interactive OpenStreetMap Pin-Drop & Drag Map Picker Dialog for Business Owners.
 * Lets the owner tap anywhere or drag the pin to pinpoint their exact shop/office coordinates,
 * with live lat/lng readout, manual coordinate adjustment, and automatic address lookup on confirm.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun ShopInteractiveMapPickerDialog(
    initialLat: Double?,
    initialLng: Double?,
    isGu: Boolean,
    onDismiss: () -> Unit,
    onLocationConfirmed: (lat: Double, lng: Double, resolvedAddress: String?) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    // Default centered in Gujarat (23.522500, 72.438600) if no prior coordinates
    val startLat = remember { initialLat?.takeIf { it in -90.0..90.0 && it != 0.0 } ?: 23.522500 }
    val startLng = remember { initialLng?.takeIf { it in -180.0..180.0 && it != 0.0 } ?: 72.438600 }
    var selectedLat by remember { mutableDoubleStateOf(startLat) }
    var selectedLng by remember { mutableDoubleStateOf(startLng) }
    var manualCoordInput by remember {
        mutableStateOf(String.format(Locale.US, "%.6f, %.6f", startLat, startLng))
    }
    var resolvingAddress by remember { mutableStateOf(false) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    val mapHtml = remember(startLat, startLng) {
        buildInteractiveSlippyMapHtml(startLat, startLng)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 20.dp)
                .testTag("shop_interactive_map_picker_dialog"),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isGu) "મેપ પર દુકાનનું લોકેશન પસંદ કરો" else "Pick Shop Location on Map",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = RoyalMaroon
                        )
                        Text(
                            text = if (isGu) "મેપ પર ટૅપ કરો અથવા લાલ પિનને ખેંચીને ચોક્કસ જગ્યાએ મૂકો"
                            else "Tap on the map or drag the red pin to your exact shop spot",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close")
                    }
                }

                // Self-contained Interactive Slippy-Tile Map WebView (Keyless OpenStreetMap + Esri Street fallback)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFFE7EFE8))
                        .border(1.2.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                ) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            WebView(ctx).apply {
                                layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                                setBackgroundColor(android.graphics.Color.parseColor("#E7EFE8"))
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                settings.loadsImagesAutomatically = true
                                settings.blockNetworkImage = false
                                settings.allowFileAccess = false
                                settings.allowContentAccess = false
                                settings.cacheMode = WebSettings.LOAD_DEFAULT
                                settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                                settings.setGeolocationEnabled(false)
                                settings.userAgentString = "${settings.userAgentString} BaglaParivarAndroid/1.0"
                                setOnTouchListener { v, event ->
                                    if (event.action == android.view.MotionEvent.ACTION_DOWN ||
                                        event.action == android.view.MotionEvent.ACTION_MOVE
                                    ) {
                                        v.parent?.requestDisallowInterceptTouchEvent(true)
                                    }
                                    false
                                }
                                webChromeClient = WebChromeClient()
                                webViewClient = object : WebViewClient() {
                                    override fun shouldOverrideUrlLoading(
                                        view: WebView?,
                                        request: WebResourceRequest?
                                    ): Boolean = true
                                }
                                addJavascriptInterface(
                                    object {
                                        @JavascriptInterface
                                        fun onPinMoved(lat: Double, lng: Double) {
                                            if (BusinessLocationHelper.isValidCoordinates(lat, lng)) {
                                                post {
                                                    selectedLat = lat
                                                    selectedLng = lng
                                                    manualCoordInput = String.format(Locale.US, "%.6f, %.6f", lat, lng)
                                                }
                                            }
                                        }
                                    },
                                    "AndroidMapBridge"
                                )
                                loadDataWithBaseURL(
                                    "https://baglaparivar.app/",
                                    mapHtml,
                                    "text/html",
                                    "UTF-8",
                                    null
                                )
                                webViewRef = this
                            }
                        }
                    )
                    DisposableEffect(Unit) {
                        onDispose {
                            webViewRef?.let { wv ->
                                runCatching {
                                    wv.removeJavascriptInterface("AndroidMapBridge")
                                    wv.stopLoading()
                                    wv.destroy()
                                }
                            }
                            webViewRef = null
                        }
                    }
                }

                // Live Coordinate Display & Direct Manual Override (syncs map pin live)
                OutlinedTextField(
                    value = manualCoordInput,
                    onValueChange = { raw ->
                        manualCoordInput = raw
                        BusinessLocationHelper.parseCoordinatesFromInput(raw)?.let { (la, ln) ->
                            selectedLat = la
                            selectedLng = ln
                            val js = String.format(Locale.US, "if(window.setPinFromNative){window.setPinFromNative(%.6f,%.6f);}", la, ln)
                            webViewRef?.evaluateJavascript(js, null)
                        }
                    },
                    label = {
                        Text(if (isGu) "પસંદ કરેલ કોઓર્ડિનેટ્સ (Lat, Lng)" else "Selected Coordinates (Lat, Lng)")
                    },
                    leadingIcon = {
                        Icon(
                            Icons.Filled.MyLocation,
                            contentDescription = null,
                            tint = RoyalMaroon,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("map_picker_coord_field")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (isGu) "રદ કરો" else "Cancel")
                    }
                    Button(
                        onClick = {
                            if (resolvingAddress) return@Button
                            resolvingAddress = true
                            scope.launch {
                                val resolved = reverseGeocodeSimple(context, selectedLat, selectedLng)
                                resolvingAddress = false
                                onLocationConfirmed(selectedLat, selectedLng, resolved)
                            }
                        },
                        enabled = !resolvingAddress,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RoyalMaroon,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1.5f)
                            .height(48.dp)
                            .testTag("map_picker_confirm_btn")
                    ) {
                        Icon(Icons.Filled.LocationOn, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = if (resolvingAddress) {
                                if (isGu) "લોકેશન સેવ થાય છે..." else "Saving..."
                            } else {
                                if (isGu) "આ લોકેશન પસંદ કરો" else "Confirm Location"
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Suppress("DEPRECATION")
private suspend fun reverseGeocodeSimple(context: Context, lat: Double, lng: Double): String? =
    withContext(Dispatchers.IO) {
        if (!Geocoder.isPresent()) return@withContext null
        runCatching {
            val geocoder = Geocoder(context, Locale.getDefault())
            val addr = geocoder.getFromLocation(lat, lng, 1)?.firstOrNull() ?: return@withContext null
            val parts = listOfNotNull(
                addr.subLocality?.takeIf { it.isNotBlank() },
                addr.locality?.takeIf { it.isNotBlank() },
                addr.subAdminArea?.takeIf { it.isNotBlank() && it != addr.locality },
                addr.adminArea?.takeIf { it.isNotBlank() }
            ).distinct()
            if (parts.isNotEmpty()) parts.joinToString(", ") else addr.getAddressLine(0)
        }.getOrNull()
    }

/**
 * 100% self-contained interactive slippy-tile map (zero external JS/CSS CDN dependencies).
 * Streams Carto Voyager road tiles with per-tile fallback to OpenStreetMap & ESRI Street Map,
 * supports smooth pan, zoom (+/-), tap-to-place, and a directly draggable red location pin.
 */
private fun buildInteractiveSlippyMapHtml(lat: Double, lng: Double): String {
    val latStr = String.format(Locale.US, "%.6f", lat)
    val lngStr = String.format(Locale.US, "%.6f", lng)
    return """
<!DOCTYPE html>
<html>
<head>
  <meta charset="utf-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no" />
  <style>
    * { box-sizing: border-box; -webkit-user-select: none; user-select: none; }
    html, body {
      margin: 0; padding: 0; width: 100%; height: 100%; overflow: hidden;
      background-color: #e7efe8;
      background-image:
        linear-gradient(to right, rgba(74, 14, 23, 0.06) 1px, transparent 1px),
        linear-gradient(to bottom, rgba(74, 14, 23, 0.06) 1px, transparent 1px);
      background-size: 32px 32px;
      font-family: -apple-system, Roboto, sans-serif;
      touch-action: none;
    }
    #mapWrap { position: relative; width: 100%; height: 100%; overflow: hidden; }
    #tileLayer { position: absolute; inset: 0; pointer-events: none; }
    .tile {
      position: absolute; width: 256px; height: 256px;
      image-rendering: auto; pointer-events: none;
    }
    #pinContainer {
      position: absolute; width: 44px; height: 52px;
      margin-left: -22px; margin-top: -48px;
      cursor: grab; z-index: 20;
      display: flex; align-items: flex-end; justify-content: center;
      filter: drop-shadow(0 4px 6px rgba(0,0,0,0.42));
      transition: transform 0.08s ease-out;
    }
    #pinContainer.dragging {
      cursor: grabbing;
      transform: scale(1.16) translateY(-4px);
    }
    #coordPill {
      position: absolute; left: 10px; bottom: 10px; z-index: 30;
      background: rgba(74, 14, 23, 0.88); color: #FFF8EC;
      border: 1px solid rgba(242, 201, 76, 0.75);
      border-radius: 99px; padding: 4px 10px;
      font-size: 11px; font-weight: 700; letter-spacing: 0.2px;
      pointer-events: none;
    }
    #controls {
      position: absolute; right: 10px; top: 10px; z-index: 30;
      display: flex; flex-direction: column; gap: 6px;
    }
    .ctrl-btn {
      width: 36px; height: 36px; border-radius: 10px;
      background: rgba(255, 255, 255, 0.96); color: #4A0E17;
      border: 1px solid rgba(74, 14, 23, 0.28);
      font-size: 19px; font-weight: 800; line-height: 1;
      display: flex; align-items: center; justify-content: center;
      box-shadow: 0 2px 6px rgba(0,0,0,0.2);
      cursor: pointer;
    }
    .ctrl-btn:active { background: #F7E8D0; }
    #attrib {
      position: absolute; right: 8px; bottom: 8px; z-index: 25;
      background: rgba(255,255,255,0.82); color: #333;
      border-radius: 6px; padding: 2px 6px; font-size: 9px;
      pointer-events: none;
    }
  </style>
</head>
<body>
  <div id="mapWrap">
    <div id="tileLayer"></div>
    <div id="pinContainer" aria-label="Shop Location Pin">
      <svg width="38" height="48" viewBox="0 0 38 48" xmlns="http://www.w3.org/2000/svg">
        <path d="M19 2C10.16 2 3 9.16 3 18c0 11.4 14.1 26.2 15.1 27.2a1.25 1.25 0 0 0 1.8 0C20.9 44.2 35 29.4 35 18 35 9.16 27.84 2 19 2z"
              fill="#D92D20" stroke="#FFFFFF" stroke-width="2.5"/>
        <circle cx="19" cy="17.5" r="6.2" fill="#FFFFFF"/>
        <circle cx="19" cy="17.5" r="2.8" fill="#B42318"/>
      </svg>
    </div>
    <div id="controls">
      <button class="ctrl-btn" id="btnZoomIn" type="button">+</button>
      <button class="ctrl-btn" id="btnZoomOut" type="button">&minus;</button>
      <button class="ctrl-btn" id="btnCenter" type="button" style="font-size:15px;">&#8982;</button>
    </div>
    <div id="coordPill">$latStr, $lngStr</div>
    <div id="attrib">&copy; OpenStreetMap contributors</div>
  </div>

  <script>
    (function() {
      var TILE = 256;
      var centerLat = $latStr;
      var centerLng = $lngStr;
      var pinLat = $latStr;
      var pinLng = $lngStr;
      var zoom = 14;
      var MIN_Z = 4, MAX_Z = 18;

      var wrap = document.getElementById('mapWrap');
      var tileLayer = document.getElementById('tileLayer');
      var pinEl = document.getElementById('pinContainer');
      var coordPill = document.getElementById('coordPill');
      var tileCache = {};

      function clampLat(la) { return Math.max(-85.0511, Math.min(85.0511, la)); }
      function normLng(ln) { return ((ln + 180) % 360 + 360) % 360 - 180; }

      function latLngToWorld(la, ln, z) {
        var scale = TILE * Math.pow(2, z);
        var x = (ln + 180) / 360 * scale;
        var sinLat = Math.sin(clampLat(la) * Math.PI / 180);
        var y = (0.5 - Math.log((1 + sinLat) / (1 - sinLat)) / (4 * Math.PI)) * scale;
        return { x: x, y: y };
      }

      function worldToLatLng(wx, wy, z) {
        var scale = TILE * Math.pow(2, z);
        var ln = wx / scale * 360 - 180;
        var n = Math.PI - 2 * Math.PI * wy / scale;
        var la = 180 / Math.PI * Math.atan(0.5 * (Math.exp(n) - Math.exp(-n)));
        return { lat: clampLat(la), lng: normLng(ln) };
      }

      function tileUrls(z, tx, ty) {
        var subs = ['a', 'b', 'c'];
        var sub = subs[Math.abs(tx + ty) % subs.length];
        return [
          'https://' + sub + '.tile.openstreetmap.org/' + z + '/' + tx + '/' + ty + '.png',
          'https://tile.openstreetmap.org/' + z + '/' + tx + '/' + ty + '.png',
          'https://server.arcgisonline.com/ArcGIS/rest/services/World_Street_Map/MapServer/tile/' + z + '/' + ty + '/' + tx
        ];
      }

      function render() {
        var w = wrap.clientWidth || window.innerWidth || 320;
        var h = wrap.clientHeight || window.innerHeight || 340;
        var cWorld = latLngToWorld(centerLat, centerLng, zoom);
        var topLeftX = cWorld.x - w / 2;
        var topLeftY = cWorld.y - h / 2;

        var minTx = Math.floor(topLeftX / TILE) - 1;
        var maxTx = Math.floor((topLeftX + w) / TILE) + 1;
        var minTy = Math.floor(topLeftY / TILE) - 1;
        var maxTy = Math.floor((topLeftY + h) / TILE) + 1;
        var maxIdx = Math.pow(2, zoom);

        var needed = {};
        for (var tx = minTx; tx <= maxTx; tx++) {
          for (var ty = minTy; ty <= maxTy; ty++) {
            if (ty < 0 || ty >= maxIdx) continue;
            var wrappedTx = ((tx % maxIdx) + maxIdx) % maxIdx;
            var key = zoom + '_' + tx + '_' + ty;
            needed[key] = true;
            var img = tileCache[key];
            if (!img) {
              img = document.createElement('img');
              img.className = 'tile';
              img.draggable = false;
              var urls = tileUrls(zoom, wrappedTx, ty);
              img.dataset.providerIdx = '0';
              img.onerror = (function(el, list) {
                return function() {
                  var next = parseInt(el.dataset.providerIdx || '0', 10) + 1;
                  if (next < list.length) {
                    el.dataset.providerIdx = String(next);
                    el.src = list[next];
                  }
                };
              })(img, urls);
              img.src = urls[0];
              tileLayer.appendChild(img);
              tileCache[key] = img;
            }
            img.style.left = Math.round(tx * TILE - topLeftX) + 'px';
            img.style.top = Math.round(ty * TILE - topLeftY) + 'px';
          }
        }

        Object.keys(tileCache).forEach(function(k) {
          if (!needed[k]) {
            var old = tileCache[k];
            if (old && old.parentNode) old.parentNode.removeChild(old);
            delete tileCache[k];
          }
        });

        var pWorld = latLngToWorld(pinLat, pinLng, zoom);
        pinEl.style.left = (pWorld.x - topLeftX) + 'px';
        pinEl.style.top = (pWorld.y - topLeftY) + 'px';
        coordPill.textContent = pinLat.toFixed(6) + ', ' + pinLng.toFixed(6);
      }

      function notifyNative() {
        if (window.AndroidMapBridge && window.AndroidMapBridge.onPinMoved) {
          window.AndroidMapBridge.onPinMoved(pinLat, pinLng);
        }
      }

      function setPinAtScreen(clientX, clientY) {
        var rect = wrap.getBoundingClientRect();
        var sx = clientX - rect.left;
        var sy = clientY - rect.top;
        var w = wrap.clientWidth || 320;
        var h = wrap.clientHeight || 340;
        var cWorld = latLngToWorld(centerLat, centerLng, zoom);
        var wx = cWorld.x - w / 2 + sx;
        var wy = cWorld.y - h / 2 + sy;
        var ll = worldToLatLng(wx, wy, zoom);
        pinLat = ll.lat;
        pinLng = ll.lng;
        render();
        notifyNative();
      }

      var mode = null; // 'pin' or 'pan'
      var startX = 0, startY = 0, moved = false;
      var panStartWorld = null;

      function getPoint(e) {
        if (e.touches && e.touches.length > 0) return { x: e.touches[0].clientX, y: e.touches[0].clientY };
        if (e.changedTouches && e.changedTouches.length > 0) return { x: e.changedTouches[0].clientX, y: e.changedTouches[0].clientY };
        return { x: e.clientX, y: e.clientY };
      }

      function onDown(e) {
        if (e.target && e.target.closest && e.target.closest('#controls')) return;
        var pt = getPoint(e);
        startX = pt.x; startY = pt.y; moved = false;
        if (e.target && e.target.closest && e.target.closest('#pinContainer')) {
          mode = 'pin';
          pinEl.classList.add('dragging');
        } else {
          mode = 'pan';
          panStartWorld = latLngToWorld(centerLat, centerLng, zoom);
        }
      }

      function onMove(e) {
        if (!mode) return;
        var pt = getPoint(e);
        var dx = pt.x - startX;
        var dy = pt.y - startY;
        if (Math.abs(dx) > 4 || Math.abs(dy) > 4) moved = true;
        if (mode === 'pin') {
          setPinAtScreen(pt.x, pt.y);
        } else if (mode === 'pan' && moved && panStartWorld) {
          var ll = worldToLatLng(panStartWorld.x - dx, panStartWorld.y - dy, zoom);
          centerLat = ll.lat;
          centerLng = ll.lng;
          render();
        }
        if (e.cancelable) e.preventDefault();
      }

      function onUp(e) {
        if (!mode) return;
        var pt = getPoint(e);
        if (mode === 'pin') {
          pinEl.classList.remove('dragging');
          if (moved) setPinAtScreen(pt.x, pt.y);
        } else if (mode === 'pan' && !moved) {
          setPinAtScreen(pt.x, pt.y);
        }
        mode = null;
        panStartWorld = null;
      }

      wrap.addEventListener('touchstart', onDown, { passive: false });
      wrap.addEventListener('touchmove', onMove, { passive: false });
      wrap.addEventListener('touchend', onUp, { passive: false });
      wrap.addEventListener('mousedown', onDown);
      window.addEventListener('mousemove', onMove);
      window.addEventListener('mouseup', onUp);

      document.getElementById('btnZoomIn').addEventListener('click', function() {
        if (zoom < MAX_Z) { zoom++; render(); }
      });
      document.getElementById('btnZoomOut').addEventListener('click', function() {
        if (zoom > MIN_Z) { zoom--; render(); }
      });
      document.getElementById('btnCenter').addEventListener('click', function() {
        centerLat = pinLat; centerLng = pinLng; render();
      });

      window.setPinFromNative = function(la, ln) {
        if (isFinite(la) && isFinite(ln)) {
          pinLat = clampLat(la);
          pinLng = normLng(ln);
          centerLat = pinLat;
          centerLng = pinLng;
          render();
        }
      };

      window.addEventListener('resize', render);
      render();
      setTimeout(render, 180);
    })();
  </script>
</body>
</html>
    """.trimIndent()
}
