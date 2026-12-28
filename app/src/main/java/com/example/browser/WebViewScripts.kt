package com.example.browser

internal object WebViewScripts {
    val MEDIA_OBSERVER_AND_SNAPSHOT: String = """
        (function(){
          function inspect(){
            var els = document.querySelectorAll('video,audio');
            var hasPlayable = false;
            var isPlaying = false;
            var hasVideo = false;
            var audible = false;
            var rate = 1.0;
            var fs = !!document.fullscreenElement;
            for (var i = 0; i < els.length; i++){
              var el = els[i];
              var isVid = el.tagName === 'VIDEO';
              var style = window.getComputedStyle ? window.getComputedStyle(el) : null;
              var hidden = style && (style.display === 'none' || style.visibility === 'hidden' || style.opacity === '0');
              var rect = isVid && el.getBoundingClientRect ? el.getBoundingClientRect() : null;
              var tinyOrZero = isVid && rect && (rect.width < 120 || rect.height < 80) && !fs;
              var isMutedAmbientBanner = isVid && el.muted && !el.controls && !fs;
              if (hidden && isVid && !fs) continue;
              if (tinyOrZero && el.muted && !el.controls) continue;
              var ready = (el.readyState || 0) >= 2;
              var hasDur = (isFinite(el.duration) && el.duration > 0.5) || (el.currentTime || 0) > 0;
              var genuineControlsOrAudio = (!el.muted && (el.volume || 0) > 0) || el.controls || fs;
              if (hasDur && (el.controls || !isMutedAmbientBanner)) {
                hasPlayable = true;
                if (isVid && !tinyOrZero) hasVideo = true;
              }
              if (!el.paused && !el.ended && ready && hasDur && genuineControlsOrAudio && !isMutedAmbientBanner) {
                isPlaying = true;
                if (isVid) hasVideo = true;
                if (!el.muted && (el.volume || 0) > 0) audible = true;
                if (el.playbackRate) rate = el.playbackRate;
              }
            }
            return JSON.stringify({playable:hasPlayable, playing:isPlaying, video:hasVideo, audible:audible, fs:fs, rate:rate});
          }
          if (!window.__novaMediaHooked) {
            window.__novaMediaHooked = true;
            var notifyTimer = null;
            var sendUpdate = function(){
              if (notifyTimer) clearTimeout(notifyTimer);
              notifyTimer = setTimeout(function(){
                try {
                  if (window.NovaMediaBridge && window.NovaMediaBridge.onMediaUpdate) {
                    window.NovaMediaBridge.onMediaUpdate(inspect());
                  }
                } catch(_) {}
              }, 120);
            };
            ['play','playing','pause','ended','emptied','error','ratechange','volumechange','fullscreenchange'].forEach(function(evt){
              document.addEventListener(evt, sendUpdate, true);
            });
          }
          return inspect();
        })();
    """.trimIndent()
}
