package com.example.jt808.api;

import com.example.jt808.common.Jt808BodyCodec;
import com.example.jt808.common.Jt808Constants;
import com.example.jt808.config.Jt808GatewayProperties;
import com.example.jt808.model.TerminalParamItem;
import com.example.jt808.server.TerminalSession;
import com.example.jt808.service.Jt808DownlinkService;
import com.example.jt808.service.TerminalSessionRegistry;
import com.example.jt808.service.dto.DownlinkResult;
import com.example.jt808.service.dto.SessionView;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/jt808")
@Validated
public class Jt808CommandController {
    private final Jt808DownlinkService downlinkService;
    private final TerminalSessionRegistry sessionRegistry;
    private final Jt808GatewayProperties properties;

    public Jt808CommandController(Jt808DownlinkService downlinkService,
                                  TerminalSessionRegistry sessionRegistry,
                                  Jt808GatewayProperties properties) {
        this.downlinkService = downlinkService;
        this.sessionRegistry = sessionRegistry;
        this.properties = properties;
    }

    @PostMapping("/commands/text")
    public ResponseEntity<DownlinkResult> sendText(@Valid @RequestBody TextCommandRequest request) {
        byte[] body = Jt808BodyCodec.encode8300Body(request.getFlag(), request.getText());
        DownlinkResult result = downlinkService.send(
                request.getTerminalPhone(),
                Jt808Constants.MSG_TEXT_MESSAGE_ISSUE,
                body,
                effectiveTimeout(request.getTimeoutMs())
        );
        return toResponse(result);
    }

    @PostMapping("/commands/track")
    public ResponseEntity<DownlinkResult> controlTrack(@Valid @RequestBody TrackControlRequest request) {
        byte[] body = Jt808BodyCodec.encode8202Body(request.getIntervalSeconds(), request.getValidSeconds());
        DownlinkResult result = downlinkService.send(
                request.getTerminalPhone(),
                Jt808Constants.MSG_TEMP_TRACK_CONTROL,
                body,
                effectiveTimeout(request.getTimeoutMs())
        );
        return toResponse(result);
    }

    @PostMapping("/commands/params")
    public ResponseEntity<DownlinkResult> setParams(@Valid @RequestBody SetTerminalParamsRequest request) {
        List<TerminalParamItem> items = request.getParams().stream()
                .map(it -> new TerminalParamItem(it.getId(), hexToBytes(it.getValueHex())))
                .toList();
        byte[] body = Jt808BodyCodec.encode8103Body(items);
        DownlinkResult result = downlinkService.send(
                request.getTerminalPhone(),
                Jt808Constants.MSG_SET_TERMINAL_PARAMS,
                body,
                effectiveTimeout(request.getTimeoutMs())
        );
        return toResponse(result);
    }

    @GetMapping("/sessions")
    public List<SessionView> sessions() {
        return sessionRegistry.allSessions().stream().map(this::toView).toList();
    }

    private SessionView toView(TerminalSession session) {
        String remoteAddress = session.getChannel() == null ? "" : String.valueOf(session.getChannel().remoteAddress());
        return new SessionView(
                session.getTerminalPhone(),
                session.isAuthenticated(),
                remoteAddress,
                session.getLastActiveAt(),
                session.getPendingCommands().size()
        );
    }

    private long effectiveTimeout(Long timeoutMs) {
        return timeoutMs == null ? properties.getCommandTimeoutMs() : timeoutMs;
    }

    private ResponseEntity<DownlinkResult> toResponse(DownlinkResult result) {
        return switch (result.status()) {
            case "ACK" -> ResponseEntity.ok(result);
            case "OFFLINE", "UNAUTH" -> ResponseEntity.status(HttpStatus.CONFLICT).body(result);
            case "TIMEOUT" -> ResponseEntity.status(HttpStatus.GATEWAY_TIMEOUT).body(result);
            default -> ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(result);
        };
    }

    private static byte[] hexToBytes(String hex) {
        String normalized = hex.replace(" ", "");
        if ((normalized.length() & 1) == 1) {
            throw new IllegalArgumentException("hex string length must be even");
        }
        byte[] out = new byte[normalized.length() / 2];
        for (int i = 0; i < out.length; i++) {
            int hi = Character.digit(normalized.charAt(i * 2), 16);
            int lo = Character.digit(normalized.charAt(i * 2 + 1), 16);
            if (hi < 0 || lo < 0) {
                throw new IllegalArgumentException("hex string contains invalid char");
            }
            out[i] = (byte) ((hi << 4) | lo);
        }
        return out;
    }
}
