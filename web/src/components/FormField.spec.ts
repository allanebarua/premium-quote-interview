import { describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import FormField from './FormField.vue'

describe('FormField', () => {
  it('shows the error and links it to the input for screen readers', () => {
    const wrapper = mount(FormField, {
      props: { id: 'name', label: 'Name', error: 'must not be blank' },
      slots: {
        default: `<template #default="{ describedBy }">
          <input id="name" :aria-describedby="describedBy" />
        </template>`,
      },
    })

    expect(wrapper.get('[role="alert"]').text()).toBe('must not be blank')
    expect(wrapper.get('input').attributes('aria-describedby')).toBe('name-error')
  })

  it('shows the hint when there is no error', () => {
    const wrapper = mount(FormField, {
      props: { id: 'phone', label: 'Phone', hint: 'Format: +2547...' },
      slots: { default: '<input id="phone" />' },
    })

    expect(wrapper.find('[role="alert"]').exists()).toBe(false)
    expect(wrapper.text()).toContain('Format: +2547...')
  })
})
