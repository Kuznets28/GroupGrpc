package astra.sgms.service;

import astra.sgms.config.DatabaseConfig;
import astra.sgms.dao.StudentGroupDao;
import astra.sgms.dao.StudentGroupDaoPsql;
import astra.sgms.grpc.SgmsGrpcServer;
import io.grpc.Server;
import io.grpc.ServerBuilder;

import java.io.IOException;
import java.util.concurrent.Executors;

public class SgmsServer {

    private final Server server;

    public SgmsServer(int port, String dbUrl, String dbUsername, String dbPassword) {
        // Создаем и настраиваем DatabaseConfig с переданными параметрами
        DatabaseConfig.configure(dbUrl, dbUsername, dbPassword);
        StudentGroupDao studentGroupDao = new StudentGroupDaoPsql();
        SgmsGrpcServer service = new SgmsGrpcServer(studentGroupDao);

        this.server = ServerBuilder.forPort(port)
                .executor(Executors.newFixedThreadPool(10))
                .addService(service)
                .build();
    }

    public void start() throws  IOException {
        server.start();

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            server.shutdown();
        }));
    }

    public void blockUntilShutdown() throws InterruptedException {
        if (server != null) {
            server.awaitTermination();
        }
    }

    public static void main(String[] args) throws IOException, InterruptedException {
        if (args.length < 4) {
            System.err.println("Usage: SgmsServer <port>");
            System.exit(1);
        }

        int port = Integer.parseInt(args[0]);
        String dbUrl = args[1];
        String dbUsername = args[2];
        String dbPassword = args[3];

        SgmsServer server = new SgmsServer(port, dbUrl, dbUsername, dbPassword);
        server.start();
        server.blockUntilShutdown();
    }
}