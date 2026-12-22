package com.example.demo.demo1;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

    @Component
      public class Main{
        @Autowired
        Arithmetic art;
        @Autowired
        Boolean bool;
        @Autowired
        Logical log;
        public void code()
        {
            System.out.println("--Hello from Main");
            art.code1();
            bool.code2();
            log.code3();
        }
    }

