package com.jecrc;

import java.util.List;

public class UserService {
   // private String userName;
//    //private List<String> userNames;
//    public UserService(List<String> userNames) {
//        this.userNames = userNames;
//        //System.out.println("User Service Created..");
//    }
//    public List<String> getUserNames()
//    {
//        return userNames;
//    }
    //Initilaization of Destroy method
 public void init(){
     System.out.println("Post Construct Method ");
 }
 public void cleanup(){
     System.out.println("Preliminary Destroy Method ");
 }

}
