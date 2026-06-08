package com.library.models;

public class Member {

    private int memberId;
    private String surname;
    private String name;
    private String phone;
    private String email;
    private String regDate;

    public Member(int memberId, String surname, String name,
                  String phone, String email, String regDate) {

        this.memberId = memberId;
        this.surname = surname;
        this.name = name;
        this.phone = phone;
        this.email = email;
        this.regDate = regDate;
    }

    public int getMemberId() {
        return memberId;
    }

    public String getSurname() {
        return surname;
    }

    public String getName() {
        return name;
    }

    public String getPhone() {
        return phone;
    }

    public String getEmail() {
        return email;
    }

    public String getRegDate() {
        return regDate;
    }
}