import Toybox.Application;
import Toybox.Communications;
import Toybox.Graphics;
import Toybox.Lang;
import Toybox.Math;
import Toybox.System;
import Toybox.Time;
import Toybox.Timer;
import Toybox.WatchUi;

class FastingView extends WatchUi.View {

    private var _timer as Timer.Timer?;
    private var _isRunning as Boolean = false;
    private var _startEpochSec as Number = 0;
    private var _targetHours as Number = 16;
    private var _lastStatus as String = "En attente";

    private const STATE_URL = "";

    function initialize() {
        View.initialize();
        var storageStart = Storage.getValue("startEpochSec");
        var storageTarget = Storage.getValue("targetHours");
        var storageRunning = Storage.getValue("isRunning");
        if (storageStart instanceof Number) { _startEpochSec = storageStart; }
        if (storageTarget instanceof Number) { _targetHours = storageTarget; }
        if (storageRunning instanceof Boolean) { _isRunning = storageRunning; }
    }

    function onShow() as Void {
        requestRemoteStateIfConfigured();
        if (_timer == null) {
            _timer = new Timer.Timer();
            _timer.start(method(:onTick), 15000, true);
        }
    }

    function onHide() as Void {
        if (_timer != null) {
            _timer.stop();
            _timer = null;
        }
    }

    function onTick() as Void {
        WatchUi.requestUpdate();
    }

    private function requestRemoteStateIfConfigured() as Void {
        if (STATE_URL.length() == 0) {
            return;
        }
        Communications.makeWebRequest(
            STATE_URL,
            null,
            {
                :method => Communications.HTTP_REQUEST_METHOD_GET,
                :responseType => Communications.HTTP_RESPONSE_CONTENT_TYPE_JSON
            },
            method(:onStateResponse)
        );
    }

    function onStateResponse(responseCode as Number, data as Dictionary or String or Null) as Void {
        if (responseCode == 200 && data instanceof Dictionary) {
            if (data.hasKey("isRunning") && data["isRunning"] instanceof Boolean) {
                _isRunning = data["isRunning"] as Boolean;
                Storage.setValue("isRunning", _isRunning);
            }
            if (data.hasKey("startEpochSec") && data["startEpochSec"] instanceof Number) {
                _startEpochSec = data["startEpochSec"] as Number;
                Storage.setValue("startEpochSec", _startEpochSec);
            }
            if (data.hasKey("targetHours") && data["targetHours"] instanceof Number) {
                _targetHours = data["targetHours"] as Number;
                Storage.setValue("targetHours", _targetHours);
            }
            _lastStatus = "Sync OK";
            WatchUi.requestUpdate();
        }
    }

    private function elapsedHours() as Float {
        if (!_isRunning || _startEpochSec <= 0) {
            return 0.0f;
        }
        var nowSec = Time.now().value();
        var diffSec = nowSec - _startEpochSec;
        if (diffSec < 0) { diffSec = 0; }
        return diffSec.toFloat() / 3600.0f;
    }

    private function stageLabel(hours as Float) as String {
        if (!_isRunning || _startEpochSec <= 0) { return "PRET"; }
        if (hours >= 24.0f) { return "CETOSE 24H+"; }
        if (hours >= 18.0f) { return "CETOSE"; }
        if (hours >= 16.0f) { return "AUTOPHAGIE"; }
        if (hours >= 12.0f) { return "LIPOLYSE"; }
        return "DIGESTION";
    }

    function onUpdate(dc as Graphics.Dc) as Void {
        var w = dc.getWidth();
        var h = dc.getHeight();
        var cx = w / 2;
        var cy = h / 2;
        var r = (w < h ? w : h) * 0.44f;

        dc.setColor(0x1A0A0C, 0x1A0A0C);
        dc.clear();

        dc.setColor(0xF5ECD7, 0xF5ECD7);
        dc.fillCircle(cx, cy, r.toNumber());
        dc.setPenWidth(3);
        dc.setColor(0xFBBF24, Graphics.COLOR_TRANSPARENT);
        dc.drawCircle(cx, cy, (r * 0.96f).toNumber());

        var maxScale = _targetHours > 24 ? _targetHours.toFloat() : 24.0f;
        var hours = elapsedHours();
        var clamped = hours < 0.0f ? 0.0f : (hours > maxScale ? maxScale : hours);

        drawStageArc(dc, cx, cy, (r * 0.60f).toNumber(), 0.0f, 12.0f, maxScale, 0x3B82F6);
        drawStageArc(dc, cx, cy, (r * 0.60f).toNumber(), 12.0f, 16.0f, maxScale, 0x10B981);
        drawStageArc(dc, cx, cy, (r * 0.60f).toNumber(), 16.0f, 18.0f, maxScale, 0xF59E0B);
        drawStageArc(dc, cx, cy, (r * 0.60f).toNumber(), 18.0f, maxScale, maxScale, 0x8B5CF6);

        var angleDeg = 225.0f + (clamped / maxScale) * 270.0f;
        var rad = Math.toRadians(angleDeg - 90.0f);
        var tipX = cx + Math.cos(rad) * (r * 0.78f);
        var tipY = cy + Math.sin(rad) * (r * 0.78f);
        dc.setPenWidth(5);
        dc.setColor(0xB91C1C, Graphics.COLOR_TRANSPARENT);
        dc.drawLine(cx, cy, tipX.toNumber(), tipY.toNumber());
        dc.setColor(0x1E140E, Graphics.COLOR_TRANSPARENT);
        dc.fillCircle(cx, cy, 8);

        var hInt = hours.toNumber();
        var mInt = ((hours - hInt.toFloat()) * 60.0f).toNumber();
        var chrono = Lang.format("$1$h$2$", [hInt.format("%d"), mInt.format("%02d")]);
        dc.setColor(0x161616, Graphics.COLOR_TRANSPARENT);
        dc.drawText(cx, cy - 28, Graphics.FONT_MEDIUM, chrono, Graphics.TEXT_JUSTIFY_CENTER);
        dc.setColor(0xB91C1C, Graphics.COLOR_TRANSPARENT);
        dc.drawText(cx, cy + 6, Graphics.FONT_XTINY, stageLabel(hours), Graphics.TEXT_JUSTIFY_CENTER);
    }

    private function drawStageArc(
        dc as Graphics.Dc,
        cx as Number,
        cy as Number,
        radius as Number,
        startH as Float,
        endH as Float,
        maxH as Float,
        color as Number
    ) as Void {
        if (endH <= startH) { return; }
        var startDeg = 225.0f + (startH / maxH) * 270.0f;
        var endDeg = 225.0f + (endH / maxH) * 270.0f;
        var ciqStart = (90.0f - startDeg).toNumber();
        var ciqEnd = (90.0f - endDeg).toNumber();
        dc.setPenWidth(14);
        dc.setColor(color, Graphics.COLOR_TRANSPARENT);
        dc.drawArc(cx, cy, radius, Graphics.ARC_CLOCKWISE, ciqStart, ciqEnd);
    }
}
