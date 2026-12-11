package com.example

import com.example.data.ForexRepository
import org.junit.Assert.*
import org.junit.Test

class ExampleUnitTest {
  @Test
  fun testRepositoryCourses() {
    val courses = ForexRepository.sampleCourses
    assertNotNull(courses)
    assertTrue(courses.isNotEmpty())
    assertEquals("Forex Masterclass: From Beginner to Pro", courses[0].title)
  }

  @Test
  fun testSubscriptionPlans() {
    val plans = ForexRepository.subscriptionPlans
    assertNotNull(plans)
    assertEquals(2, plans.size)
  }
}
