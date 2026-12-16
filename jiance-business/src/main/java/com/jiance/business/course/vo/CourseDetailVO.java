package com.jiance.business.course.vo;

import com.fasterxml.jackson.annotation.JsonUnwrapped;
import com.jiance.business.contact.ContactBook;

/** 课程购买前只展示课程资料和联系教务入口。 */
public class CourseDetailVO extends CourseCardVO
{
    @JsonUnwrapped
    private ContactBook.Advisor advisor;
    public ContactBook.Advisor getAdvisor() { return advisor; }
    public void setAdvisor(ContactBook.Advisor advisor) { this.advisor = advisor; }
}
