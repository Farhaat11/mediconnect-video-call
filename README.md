# MediConnect Video Call - WebRTC Signaling Server

A Spring Boot WebSocket signaling server for peer-to-peer video consultations between doctors and patients using WebRTC.

## 🎯 Overview

This project provides the **backend signaling infrastructure** for real-time video calls in the MediConnect healthcare platform. It uses WebSockets to facilitate WebRTC connection setup between peers without handling the actual video/audio streams.

### Architecture

```
┌─────────────┐                    ┌──────────────────┐                    ┌─────────────┐
│   Patient   │◄────WebSocket─────►│  Signaling       │◄────WebSocket─────►│   Doctor    │
│  (Browser)  │     (Port 8080)    │  Server          │     (Port 8080)    │  (Browser)  │
└─────────────┘                    │  (Spring Boot)   │                    └─────────────┘
       │                            └──────────────────┘                           │
       │                                                                           │
       └─────────────────────────WebRTC P2P Connection──────────────────────────┘
                              (Direct video/audio streams)
```

**Key Principle:** The signaling server only coordinates connection setup. Once established, video/audio flows directly between peers (peer-to-peer).

---

## 🏗️ Backend Architecture

### Components

#### 1. **SignalingHandler** (`handler/SignalingHandler.java`)
Manages WebSocket connections and message routing.

**Responsibilities:**
- Room management (max 2 users per appointment)
- Message forwarding between peers
- Connection lifecycle management

**Supported Messages:**
- `JOIN` - User joins a video call room
- `OFFER` - WebRTC offer (from patient)
- `ANSWER` - WebRTC answer (from doctor)
- `ICE` - ICE candidate exchange
- `USER_JOINED` - Notification when peer joins
- `ROOM_JOINED` - Confirmation of room join

#### 2. **WebSocketConfig** (`config/WebSocketConfig.java`)
Configures WebSocket endpoint.

**Endpoint:** `ws://localhost:8080/ws/video`

#### 3. **SignalingMessage** (`model/SignalingMessage.java`)
Data model for signaling messages.

**Fields:**
- `type` - Message type
- `appointmentId` - Room identifier
- `sdp` - Session Description Protocol data
- `candidate` - ICE candidate data

---

## 🌐 Frontend WebRTC Integration

The frontend (React) uses the browser's WebRTC API to establish peer-to-peer connections.

### Patient Flow (Caller)

Located in: `mediconnect-landing-page/src/Pages/PatientVideoCall.jsx`

```javascript
// 1. Connect to signaling server
websocket = new WebSocket("ws://localhost:8080/ws/video");

// 2. Get camera/microphone access
stream = await navigator.mediaDevices.getUserMedia({ video: true, audio: true });

// 3. Create peer connection
peerConnection = new RTCPeerConnection({
  iceServers: [{ urls: "stun:stun.l.google.com:19302" }]
});

// 4. Send JOIN message
sendMessage({ type: "JOIN", appointmentId: "..." });

// 5. When doctor joins, create and send OFFER
const offer = await peerConnection.createOffer();
await peerConnection.setLocalDescription(offer);
sendMessage({ type: "OFFER", sdp: offer, appointmentId: "..." });

// 6. Receive ANSWER from doctor
// 7. Exchange ICE candidates
// 8. Video connection established!
```

### Doctor Flow (Answerer)

Located in: `mediconnect-landing-page/src/Pages/DoctorVideoCall.jsx`

```javascript
// 1. Connect to signaling server
websocket = new WebSocket("ws://localhost:8080/ws/video");

// 2. Get camera/microphone access
stream = await navigator.mediaDevices.getUserMedia({ video: true, audio: true });

// 3. Create peer connection
peerConnection = new RTCPeerConnection({
  iceServers: [{ urls: "stun:stun.l.google.com:19302" }]
});

// 4. Send JOIN message
sendMessage({ type: "JOIN", appointmentId: "..." });

// 5. Receive OFFER from patient
await peerConnection.setRemoteDescription(new RTCSessionDescription(offer));

// 6. Create and send ANSWER
const answer = await peerConnection.createAnswer();
await peerConnection.setLocalDescription(answer);
sendMessage({ type: "ANSWER", sdp: answer, appointmentId: "..." });

// 7. Exchange ICE candidates
// 8. Video connection established!
```

---

## 🔄 Complete WebRTC Flow

```
Patient                 Signaling Server              Doctor
   │                           │                         │
   │──JOIN──────────────────►  │                         │
   │◄────ROOM_JOINED──────────│                         │
   │                           │                         │
   │                           │  ◄──────JOIN────────────│
   │◄────USER_JOINED──────────│                         │
   │                           │──ROOM_JOINED (hasPeer)─►│
   │                           │                         │
   │──OFFER─────────────────► │                         │
   │                           │──OFFER──────────────────►│
   │                           │                         │
   │                           │ ◄──────ANSWER───────────│
   │◄────ANSWER───────────────│                         │
   │                           │                         │
   │──ICE───────────────────► │                         │
   │                           │──ICE────────────────────►│
   │                           │                         │
   │                           │ ◄──────ICE──────────────│
   │◄────ICE──────────────────│                         │
   │                           │                         │
   └───────────────P2P Video Connection Established──────┘
```

---

## 🛠️ Technology Stack

### Backend
- **Spring Boot 3.x** - Application framework
- **Spring WebSocket** - WebSocket support
- **Jackson** - JSON serialization
- **SLF4J** - Logging

### Frontend (React)
- **WebRTC API** - Browser native API for P2P connections
- **WebSocket API** - Browser native WebSocket client
- **React 18** - UI framework

---

## 🚀 Getting Started

### Prerequisites
- Java 21 or higher
- Maven 3.6+
- Node.js 18+ (for frontend)

### Backend Setup

1. **Clone the repository**
```bash
cd mediconnect-video-call
```

2. **Build the project**
```bash
./mvnw clean install
```

3. **Run the server**
```bash
./mvnw spring-boot:run
```

Server starts on: `http://localhost:8080`
WebSocket endpoint: `ws://localhost:8080/ws/video`

### Frontend Setup

1. **Navigate to React app**
```bash
cd mediconnect-landing-page
```

2. **Install dependencies**
```bash
npm install
```

3. **Update WebSocket URL** (if needed)
In `src/Pages/PatientVideoCall.jsx` and `DoctorVideoCall.jsx`:
```javascript
websocket.current = new WebSocket("ws://localhost:8080/ws/video");
```

4. **Start the React app**
```bash
npm start
```

---

## 📡 WebSocket Message Format

### JOIN Message
```json
{
  "type": "JOIN",
  "appointmentId": "12345"
}
```

### OFFER Message
```json
{
  "type": "OFFER",
  "appointmentId": "12345",
  "sdp": {
    "type": "offer",
    "sdp": "v=0\r\no=- ..."
  }
}
```

### ANSWER Message
```json
{
  "type": "ANSWER",
  "appointmentId": "12345",
  "sdp": {
    "type": "answer",
    "sdp": "v=0\r\no=- ..."
  }
}
```

### ICE Candidate Message
```json
{
  "type": "ICE",
  "appointmentId": "12345",
  "candidate": {
    "candidate": "candidate:...",
    "sdpMLineIndex": 0,
    "sdpMid": "0"
  }
}
```

---

## 🔐 Security Considerations

### Current Implementation
- ✅ Room-based isolation using `appointmentId`
- ✅ Maximum 2 users per room
- ✅ STUN server for NAT traversal
- ⚠️ CORS enabled for all origins (development only)

### Production Recommendations
1. **Restrict CORS** - Allow only your frontend domain
2. **Add Authentication** - Validate JWT tokens in WebSocket handshake
3. **Use TURN Server** - For clients behind restrictive NATs/firewalls
4. **Enable WSS** - Use secure WebSocket (WSS) instead of WS
5. **Rate Limiting** - Prevent abuse of WebSocket connections

---

## 🧪 Testing

### Test WebSocket Connection
```bash
# Using wscat
npm install -g wscat
wscat -c ws://localhost:8080/ws/video

# Send JOIN message
{"type":"JOIN","appointmentId":"test123"}
```

### Test Video Call
1. Start backend server
2. Start frontend React app
3. Open two browser windows (or use incognito + regular)
4. One window: Login as Doctor, join video call
5. Other window: Login as Patient, join same appointment
6. Video connection should establish automatically

---

## 📂 Project Structure

```
mediconnect-video-call/
├── src/main/java/com/example/mediconnect_video_call/
│   ├── MediconnectVideoCallApplication.java    # Main application
│   ├── config/
│   │   └── WebSocketConfig.java                # WebSocket configuration
│   ├── handler/
│   │   └── SignalingHandler.java               # WebSocket message handler
│   └── model/
│       └── SignalingMessage.java                # Message data model
├── pom.xml                                      # Maven dependencies
└── README.md                                    # This file
```

---

## 🐛 Troubleshooting

### WebSocket Connection Fails
- Verify backend is running on port 8080
- Check firewall settings
- Ensure frontend is using correct WebSocket URL

### Video Not Showing
- Grant camera/microphone permissions in browser
- Check browser console for WebRTC errors
- Verify STUN server is accessible

### ICE Connection Fails
- Check if behind restrictive firewall
- May need TURN server for relay
- Verify network supports UDP

---

## 📚 Learn More

### WebRTC Resources
- [WebRTC Official Site](https://webrtc.org/)
- [MDN WebRTC API](https://developer.mozilla.org/en-US/docs/Web/API/WebRTC_API)
- [WebRTC for the Curious](https://webrtcforthecurious.com/)

### Spring WebSocket
- [Spring WebSocket Guide](https://spring.io/guides/gs/messaging-stomp-websocket/)
- [Spring WebSocket Reference](https://docs.spring.io/spring-framework/reference/web/websocket.html)

---

## 📄 License

This project is part of the MediConnect healthcare platform.

---

## 👥 Contributors

Developed as part of MediConnect - Virtual Healthcare Platform

---

## 🔮 Future Enhancements

- [ ] Screen sharing support
- [ ] Recording functionality
- [ ] Chat during video call
- [ ] Quality metrics and monitoring
- [ ] Multi-party calls support
- [ ] TURN server integration
- [ ] End-to-end encryption
