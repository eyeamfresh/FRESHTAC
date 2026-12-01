/*
 * FRESHTAC - ESP32 Relay Controller Firmware
 * 
 * Endpoints:
 *   GET /relay?r=<0-5>&a=<on|off>   - Control a relay
 *   GET /telemetry                  - Returns JSON: {"voltage":13.2,"temp_c":17.5,"elevation_m":378}
 *   GET /status                     - Returns relay states as JSON
 * 
 * Wi-Fi AP Mode: SSID "FRESHTAC", Password "offroad2026", IP 192.168.4.1
 * 
 * Hardware: ESP32-WROOM-32E 6-channel 12V relay board
 * Relay GPIO pins: 25, 26, 27, 14, 12, 13 (adjust to match your board's silkscreen)
 */

#include <WiFi.h>
#include <WebServer.h>

// --- Wi-Fi Access Point Settings ---
const char* apSsid     = "FRESHTAC";
const char* apPassword = "offroad2026";

// --- Relay GPIO Pins (6 relays) ---
// Adjust these to match your physical board's silkscreen
const int relayPins[6] = {25, 26, 27, 14, 12, 13};
bool relayState[6] = {false, false, false, false, false, false};

// --- Analog Inputs (telemetry) ---
// GPIO 34 = voltage divider (vehicle 12V)
// GPIO 35 = temperature sensor (thermistor or digital)
// GPIO 34/35/36/39 are ADC1 pins safe for input
const int pinVoltage = 34;
const int pinTemp    = 35;

// --- Web Server ---
WebServer server(80);

// Voltage divider calibration: adjust based on your resistor values
// Vehicle 12V -> divided down to ~3.3V max for ESP32 ADC
const float vRef = 3.3;
const int adcResolution = 4095; // 12-bit ADC
const float voltageDividerRatio = 5.2; // (R1+R2)/R2, calibrate for your circuit

void setup() {
  Serial.begin(115200);
  delay(1000);

  // Initialize relay pins
  for (int i = 0; i < 6; i++) {
    pinMode(relayPins[i], OUTPUT);
    digitalWrite(relayPins[i], LOW); // relays off initially
  }

  // Start Wi-Fi Access Point
  WiFi.softAP(apSsid, apPassword);
  IPAddress ip = WiFi.softAPIP();
  Serial.print("AP SSID: "); Serial.println(apSsid);
  Serial.print("AP IP: "); Serial.println(ip);

  // --- Routes ---

  // Relay control: GET /relay?r=<0-5>&a=<on|off>
  server.on("/relay", HTTP_GET, []() {
    if (!server.hasArg("r") || !server.hasArg("a")) {
      server.send(400, "text/plain", "Missing parameters: ?r=<index>&a=<on|off>");
      return;
    }

    int relay = server.arg("r").toInt();
    String action = server.arg("a");

    if (relay < 0 || relay > 5) {
      server.send(400, "text/plain", "Relay index must be 0-5");
      return;
    }

    if (action == "on") {
      digitalWrite(relayPins[relay], HIGH);
      relayState[relay] = true;
    } else if (action == "off") {
      digitalWrite(relayPins[relay], LOW);
      relayState[relay] = false;
    } else {
      server.send(400, "text/plain", "Action must be 'on' or 'off'");
      return;
    }

    Serial.printf("Relay %d -> %s\n", relay, action.c_str());
    server.sendHeader("Location", "/");
    server.send(303);
  });

  // Telemetry: GET /telemetry
  server.on("/telemetry", HTTP_GET, []() {
    float voltage = readVoltage();
    float tempC   = readTemperature();
    float elevationM = readElevation(); // placeholder: GPS or barometric later

    String json = "{";
    json += "\"voltage\":" + String(voltage, 2) + ",";
    json += "\"temp_c\":" + String(tempC, 1) + ",";
    json += "\"elevation_m\":" + String(elevationM, 1);
    json += "}";

    server.send(200, "application/json", json);
  });

  // Status: GET /status
  server.on("/status", HTTP_GET, []() {
    String json = "{";
    for (int i = 0; i < 6; i++) {
      json += "\"r" + String(i) + "\":" + (relayState[i] ? "true" : "false");
      if (i < 5) json += ",";
    }
    json += "}";
    server.send(200, "application/json", json);
  });

  // Root: simple HTML control page (fallback for browser testing)
  server.on("/", HTTP_GET, []() {
    String html = R"rawliteral(
<!DOCTYPE html>
<html>
<head><meta name="viewport" content="width=device-width, initial-scale=1"><title>FRESHTAC</title>
<style>
body{font-family:sans-serif;text-align:center;background:#121212;color:#eee;padding:20px;}
h1{color:#00ff00;}
.card{display:inline-block;margin:10px;padding:20px;background:#1e1e1e;border:2px solid #333;border-radius:12px;min-width:120px;}
.card.on{border-color:#00ff00;}
button{padding:12px 24px;font-size:16px;cursor:pointer;border:none;border-radius:6px;}
.onbtn{background:#00ff00;color:#000;} .offbtn{background:#ff4444;color:#fff;}
</style>
</head>
<body>
<h1>FRESHTAC Relay Controller</h1>
<p>ESP32 IP: 192.168.4.1</p>
<script>
async function toggle(relay, action) {
  await fetch(`/relay?r=${relay}&a=${action}`);
  location.reload();
}
</script>
)rawliteral";

    for (int i = 0; i < 6; i++) {
      bool isOn = relayState[i];
      html += "<div class='card " + String(isOn ? "on" : "") + "'>";
      html += "<h3>Relay " + String(i + 1) + "</h3>";
      html += "<p>Status: " + String(isOn ? "ON" : "OFF") + "</p>";
      html += "<button class='" + String(isOn ? "offbtn" : "onbtn") + "' onclick='toggle(" + String(i) + ",'" + String(isOn ? "off" : "on") + "')>";
      html += String(isOn ? "Turn OFF" : "Turn ON") + "</button></div>";
    }

    html += R"rawliteral(
</body>
</html>
)rawliteral";
    server.send(200, "text/html", html);
  });

  server.begin();
  Serial.println("HTTP server started");
}

void loop() {
  server.handleClient();
  delay(10);
}

// --- Telemetry Readers ---

float readVoltage() {
  // Read ADC and convert to voltage using divider ratio
  int adc = analogRead(pinVoltage);
  float vAdc = (adc / (float)adcResolution) * vRef;
  float vehicleVoltage = vAdc * voltageDividerRatio;

  // Sanity check: if unpowered, return 0
  if (vehicleVoltage < 1.0) return 0.0;

  return vehicleVoltage;
}

float readTemperature() {
  // Placeholder: read from analog temp sensor or return simulated value
  // Replace with actual thermistor / DS18B20 / BME280 reading
  int adc = analogRead(pinTemp);
  // Simple linear mapping (calibrate for your sensor)
  float tempC = (adc / (float)adcResolution) * 50.0; // 0-50°C range
  return tempC;
}

float readElevation() {
  // Placeholder: elevation requires GPS (e.g., NEO-6M) or barometric sensor (BMP280)
  // Return 0 until hardware is added
  return 0.0;
}