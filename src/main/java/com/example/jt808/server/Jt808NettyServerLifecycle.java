package com.example.jt808.server;

import com.example.jt808.config.Jt808GatewayProperties;
import io.netty.bootstrap.ServerBootstrap;
import io.netty.channel.Channel;
import io.netty.channel.ChannelFuture;
import io.netty.channel.ChannelOption;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.nio.NioServerSocketChannel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.SmartLifecycle;
import org.springframework.stereotype.Component;

@Component
public class Jt808NettyServerLifecycle implements SmartLifecycle {
    private static final Logger log = LoggerFactory.getLogger(Jt808NettyServerLifecycle.class);

    private final Jt808GatewayProperties properties;
    private final Jt808ChannelInitializer channelInitializer;

    private volatile boolean running;
    private EventLoopGroup boss;
    private EventLoopGroup worker;
    private Channel serverChannel;

    public Jt808NettyServerLifecycle(Jt808GatewayProperties properties, Jt808ChannelInitializer channelInitializer) {
        this.properties = properties;
        this.channelInitializer = channelInitializer;
    }

    @Override
    public synchronized void start() {
        if (running) {
            return;
        }
        boss = new NioEventLoopGroup(1);
        worker = new NioEventLoopGroup();
        try {
            ServerBootstrap bootstrap = new ServerBootstrap();
            bootstrap.group(boss, worker)
                    .channel(NioServerSocketChannel.class)
                    .childOption(ChannelOption.SO_KEEPALIVE, true)
                    .childHandler(channelInitializer);
            ChannelFuture bindFuture = bootstrap.bind(properties.getGatewayPort()).sync();
            serverChannel = bindFuture.channel();
            running = true;
            log.info("JT808 gateway started on port {}", properties.getGatewayPort());
        } catch (Exception e) {
            shutdownQuietly();
            throw new IllegalStateException("failed to start JT808 gateway", e);
        }
    }

    @Override
    public synchronized void stop() {
        shutdownQuietly();
    }

    @Override
    public void stop(Runnable callback) {
        stop();
        callback.run();
    }

    @Override
    public boolean isRunning() {
        return running;
    }

    @Override
    public int getPhase() {
        return Integer.MAX_VALUE - 100;
    }

    @Override
    public boolean isAutoStartup() {
        return true;
    }

    private void shutdownQuietly() {
        if (!running && boss == null && worker == null) {
            return;
        }
        try {
            if (serverChannel != null) {
                serverChannel.close().syncUninterruptibly();
            }
            if (worker != null) {
                worker.shutdownGracefully().syncUninterruptibly();
            }
            if (boss != null) {
                boss.shutdownGracefully().syncUninterruptibly();
            }
        } finally {
            running = false;
            serverChannel = null;
            worker = null;
            boss = null;
            log.info("JT808 gateway stopped");
        }
    }
}
