
package com.photostore.photostore;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class PhotoStoreApplication {

    public static void main(String[] args) {

        SpringApplication.run(
                PhotoStoreApplication.class,
                args
        );

        System.out.println(
                "======================================"
        );

        System.out.println(
                "       PHOTOSTORE STARTED!"
        );

        System.out.println(
                "       http://localhost:8080"
        );

        System.out.println(
                "======================================"
        );
    }
}
