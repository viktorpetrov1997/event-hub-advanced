package com.eventhub;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

@EnableFeignClients
@SpringBootApplication
public class EventhubApplication
{
	public static void main(String[] args)
	{
		SpringApplication.run(EventhubApplication.class, args);
	}
}
