package com.example.mediconnect_video_call.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Message format for WebRTC signaling.
 * type: JOIN, OFFER, ANSWER, ICE
 * appointmentId: Room identifier for the video call
 * sdp: Session Description Protocol data (for OFFER/ANSWER)
 * candidate: ICE candidate data (for ICE messages)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class SignalingMessage {

    private String type;
    private String appointmentId;
    private Object sdp;
    private Object candidate;

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getAppointmentId() {
        return appointmentId;
    }

    public void setAppointmentId(String appointmentId) {
        this.appointmentId = appointmentId;
    }

    public Object getSdp() {
        return sdp;
    }

    public void setSdp(Object sdp) {
        this.sdp = sdp;
    }

    public Object getCandidate() {
        return candidate;
    }

    public void setCandidate(Object candidate) {
        this.candidate = candidate;
    }
}
