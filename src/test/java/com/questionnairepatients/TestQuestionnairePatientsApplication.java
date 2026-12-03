package com.questionnairepatients;

import org.springframework.boot.SpringApplication;

public class TestQuestionnairePatientsApplication {

	public static void main(String[] args) {
		SpringApplication.from(QuestionnairePatientsApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
