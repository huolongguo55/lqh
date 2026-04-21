<template>
  <div class="page-shell">
    <div class="page-shell__content stack">
      <PageHero eyebrow="Admin / Students" title="学生管理" description="学生信息、账号与健康档案管理。">
        <template #actions>
          <button class="button" @click="openStudentModal()">新增学生</button>
        </template>
      </PageHero>

      <div v-if="errorMessage" class="notice notice--error">{{ errorMessage }}</div>
      <div v-if="successMessage" class="notice notice--success">{{ successMessage }}</div>

      <section class="glass-card panel stack">
        <div class="toolbar">
          <input v-model.trim="filters.search" placeholder="搜索姓名或学号" />
          <input v-model.trim="filters.major" placeholder="专业筛选" />
          <input v-model.trim="filters.grade" placeholder="年级筛选" />
          <select v-model="filters.health_status">
            <option value="">全部健康状态</option>
            <option value="良好">良好</option>
            <option value="异常">异常</option>
          </select>
          <button class="button button--secondary" @click="loadStudents">查询</button>
          <button class="button button--ghost" @click="resetFilters">重置</button>
        </div>

        <table v-if="students.length" class="data-table">
          <thead>
            <tr>
              <th>学号</th>
              <th>姓名</th>
              <th>专业</th>
              <th>年级</th>
              <th>健康状态</th>
              <th>账号状态</th>
              <th>操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="student in students" :key="student.id">
              <td>{{ student.student_id }}</td>
              <td>{{ student.full_name }}</td>
              <td>{{ student.major }}</td>
              <td>{{ student.grade }}</td>
              <td><StatusBadge :label="student.health_status" :tone="student.health_status === '异常' ? 'danger' : 'success'" /></td>
              <td><StatusBadge :label="student.is_active ? '启用' : '禁用'" :tone="student.is_active ? 'success' : 'default'" /></td>
              <td>
                <div class="action-stack">
                  <button class="link-button" @click="openHealthProfile(student)">健康档案</button>
                  <button class="link-button" @click="openStudentModal(student)">编辑</button>
                  <button class="link-button" @click="deleteStudent(student.id)">删除</button>
                </div>
              </td>
            </tr>
          </tbody>
        </table>
        <div v-else-if="loading" class="empty-state">学生数据加载中...</div>
        <div v-else class="empty-state">暂无学生数据。</div>
      </section>
    </div>

    <BaseModal :open="studentModalOpen" :title="studentDraft.id ? '编辑学生' : '新增学生'" eyebrow="Student Form" @close="studentModalOpen = false">
      <div class="form-grid">
        <div class="form-grid form-grid--two">
          <div class="field">
            <label>学号</label>
            <input
              v-model.trim="studentDraft.student_id"
              :disabled="Boolean(studentDraft.id)"
              :class="{ 'field-control--invalid': isStudentFieldInvalid('student_id') }"
              @blur="touchStudentField('student_id')"
            />
            <p class="field-help" :class="{ 'field-help--error': isStudentFieldInvalid('student_id') }">
              {{ studentFieldMessage('student_id') }}
            </p>
          </div>
          <div class="field">
            <label>用户名</label>
            <input
              v-model.trim="studentDraft.username"
              :disabled="Boolean(studentDraft.id)"
              :class="{ 'field-control--invalid': isStudentFieldInvalid('username') }"
              @blur="touchStudentField('username')"
            />
            <p class="field-help" :class="{ 'field-help--error': isStudentFieldInvalid('username') }">
              {{ studentFieldMessage('username') }}
            </p>
          </div>
        </div>
        <div class="form-grid form-grid--two">
          <div class="field">
            <label>姓名</label>
            <input
              v-model.trim="studentDraft.full_name"
              :class="{ 'field-control--invalid': isStudentFieldInvalid('full_name') }"
              @blur="touchStudentField('full_name')"
            />
            <p class="field-help" :class="{ 'field-help--error': isStudentFieldInvalid('full_name') }">
              {{ studentFieldMessage('full_name') }}
            </p>
          </div>
          <div class="field">
            <label>邮箱</label>
            <input
              v-model.trim="studentDraft.email"
              :class="{ 'field-control--invalid': isStudentFieldInvalid('email') }"
              @blur="touchStudentField('email')"
            />
            <p class="field-help" :class="{ 'field-help--error': isStudentFieldInvalid('email') }">
              {{ studentFieldMessage('email') }}
            </p>
          </div>
        </div>
        <div class="form-grid form-grid--two">
          <div class="field">
            <label>专业</label>
            <input
              v-model.trim="studentDraft.major"
              :class="{ 'field-control--invalid': isStudentFieldInvalid('major') }"
              @blur="touchStudentField('major')"
            />
            <p class="field-help" :class="{ 'field-help--error': isStudentFieldInvalid('major') }">
              {{ studentFieldMessage('major') }}
            </p>
          </div>
          <div class="field">
            <label>年级</label>
            <input
              v-model.trim="studentDraft.grade"
              :class="{ 'field-control--invalid': isStudentFieldInvalid('grade') }"
              @blur="touchStudentField('grade')"
            />
            <p class="field-help" :class="{ 'field-help--error': isStudentFieldInvalid('grade') }">
              {{ studentFieldMessage('grade') }}
            </p>
          </div>
        </div>
        <div class="form-grid form-grid--two">
          <div class="field">
            <label>班级</label>
            <input
              v-model.trim="studentDraft.class_name"
              :class="{ 'field-control--invalid': isStudentFieldInvalid('class_name') }"
              @blur="touchStudentField('class_name')"
            />
            <p class="field-help" :class="{ 'field-help--error': isStudentFieldInvalid('class_name') }">
              {{ studentFieldMessage('class_name') }}
            </p>
          </div>
          <div class="field">
            <label>电话</label>
            <input
              v-model.trim="studentDraft.phone"
              :class="{ 'field-control--invalid': isStudentFieldInvalid('phone') }"
              @blur="touchStudentField('phone')"
            />
            <p class="field-help" :class="{ 'field-help--error': isStudentFieldInvalid('phone') }">
              {{ studentFieldMessage('phone') }}
            </p>
          </div>
        </div>
        <div class="form-grid form-grid--two">
          <div class="field">
            <label>性别</label>
            <select v-model="studentDraft.gender">
              <option value="">未设置</option>
              <option value="男">男</option>
              <option value="女">女</option>
              <option value="未知">未知</option>
            </select>
          </div>
          <div class="field">
            <label>生日</label>
            <input v-model="studentDraft.dob" type="date" />
          </div>
        </div>
        <div class="field">
          <label>健康状态</label>
          <select v-model="studentDraft.health_status">
            <option value="良好">良好</option>
            <option value="异常">异常</option>
          </select>
        </div>
        <div v-if="!studentDraft.id" class="field">
          <label>初始密码</label>
          <input
            v-model.trim="studentDraft.password"
            type="password"
            :class="{ 'field-control--invalid': isStudentFieldInvalid('password') }"
            @blur="touchStudentField('password')"
          />
          <p class="field-help" :class="{ 'field-help--error': isStudentFieldInvalid('password') }">
            {{ studentFieldMessage('password') }}
          </p>
        </div>
        <button class="button" :disabled="actionLoading" @click="submitStudent">
          {{ actionLoading ? '保存中...' : '保存学生信息' }}
        </button>
      </div>
    </BaseModal>

    <BaseModal :open="healthModalOpen" title="健康档案" eyebrow="Health Profile" size="lg" @close="healthModalOpen = false">
      <div class="stack">
        <div class="form-grid form-grid--two">
          <div class="field">
            <label>血型</label>
            <input v-model.trim="healthDraft.blood_type" />
          </div>
          <div class="field">
            <label>最近体检时间</label>
            <input v-model="healthDraft.last_checkup_date" type="datetime-local" />
          </div>
        </div>
        <div class="field">
          <label>过敏史，多个用逗号分隔</label>
          <input v-model.trim="healthDraft.allergies_text" />
        </div>
        <div class="form-grid form-grid--two">
          <div class="field">
            <label>紧急联系人</label>
            <input v-model.trim="healthDraft.emergency_contact.name" />
          </div>
          <div class="field">
            <label>联系电话</label>
            <input v-model.trim="healthDraft.emergency_contact.phone" />
          </div>
        </div>
        <div class="field">
          <label>关系</label>
          <input v-model.trim="healthDraft.emergency_contact.relationship" />
        </div>
        <div class="field">
          <label>既往病史，每行格式：疾病|日期|备注</label>
          <textarea v-model="healthDraft.medical_history_text" rows="6"></textarea>
        </div>
        <button class="button" :disabled="actionLoading || !healthStudentId" @click="submitHealthProfile">
          {{ actionLoading ? '保存中...' : '保存健康档案' }}
        </button>
      </div>
    </BaseModal>
  </div>
</template>
<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import PageHero from '@/components/common/PageHero.vue'
import StatusBadge from '@/components/common/StatusBadge.vue'
import BaseModal from '@/components/common/BaseModal.vue'
import { studentService } from '@/services/http/student'
import type { HealthProfile, Student } from '@/types/student'
import {
  getAdminFieldFeedback,
  validateStudentDraft as validateStudentFormDraft,
  type AdminFieldKey
} from '@/utils/adminFormValidation'

// 椤甸潰绾х姸鎬侀泦涓斁鍦ㄨ繖閲岋紝妯℃澘鍙礋璐ｆ覆鏌撳垪琛ㄣ€佸脊绐楀拰鍙嶉娑堟伅銆?
const students = ref<Student[]>([])
const loading = ref(false)
const actionLoading = ref(false)
const errorMessage = ref('')
const successMessage = ref('')
const studentModalOpen = ref(false)
const healthModalOpen = ref(false)
const healthStudentId = ref<number | null>(null)

// 鏌ヨ鏉′欢鐩存帴鏄犲皠鍒板悗绔垎椤垫帴鍙ｏ紝绌哄瓧绗︿覆浼氬湪鎻愪氦璇锋眰鏃惰浆鎹负 undefined銆?
const filters = reactive({
  search: '',
  major: '',
  grade: '',
  health_status: ''
})

// 瀛︾敓寮圭獥澶嶇敤鍚屼竴浠借崏绋挎暟鎹紱id 涓?0 琛ㄧず鏂板锛屽惁鍒欒〃绀虹紪杈戙€?
const studentDraft = reactive({
  id: 0,
  student_id: '',
  username: '',
  password: '',
  email: '',
  full_name: '',
  major: '',
  grade: '',
  class_name: '',
  phone: '',
  gender: '',
  dob: '',
  health_status: '鑹ソ'
})

const studentFormFields: AdminFieldKey[] = [
  'student_id',
  'username',
  'full_name',
  'email',
  'major',
  'grade',
  'class_name',
  'phone',
  'password'
]

const studentTouched = reactive<Partial<Record<AdminFieldKey, boolean>>>({})

// 鍋ュ悍妗ｆ涓暟缁勫瓧娈靛厛鐢ㄦ枃鏈紪杈戯紝鎻愪氦鍓嶅啀鎷嗗垎鎴愬悗绔渶瑕佺殑缁撴瀯銆?
const healthDraft = reactive({
  blood_type: '',
  last_checkup_date: '',
  allergies_text: '',
  medical_history_text: '',
  emergency_contact: {
    name: '',
    phone: '',
    relationship: ''
  }
})

const resetMessages = () => {
  errorMessage.value = ''
  successMessage.value = ''
}

const resolveValidationError = (error: unknown, fallback: string): string => {
  if (!(error instanceof Error)) {
    return fallback
  }
  const details = (error as Error & { details?: { fields?: Record<string, string> } }).details
  const fields = details?.fields
  if (fields) {
    const firstMessage = Object.values(fields)[0]
    if (firstMessage) {
      return firstMessage
    }
  }
  return error.message || fallback
}

const studentFieldValue = (field: AdminFieldKey): string => String(studentDraft[field as keyof typeof studentDraft] ?? '')

const touchStudentField = (field: AdminFieldKey): void => {
  studentTouched[field] = true
}

const resetStudentTouched = (): void => {
  studentFormFields.forEach((field) => {
    studentTouched[field] = false
  })
}

const touchAllStudentFields = (): void => {
  studentFormFields
    .filter((field) => field !== 'password' || !studentDraft.id)
    .forEach(touchStudentField)
}

const studentFieldMessage = (field: AdminFieldKey): string => {
  return getAdminFieldFeedback(field, studentFieldValue(field), Boolean(studentTouched[field])).message
}

const isStudentFieldInvalid = (field: AdminFieldKey): boolean => {
  return getAdminFieldFeedback(field, studentFieldValue(field), Boolean(studentTouched[field])).invalid
}

const loadStudents = async (): Promise<void> => {
 
  loading.value = true
  resetMessages()
  try {
    const response = await studentService.getStudents({
      page: 1,
      page_size: 200,
      search: filters.search || undefined,
      major: filters.major || undefined,
      grade: filters.grade || undefined,
      health_status: filters.health_status || undefined
    })
    students.value = response.items
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '鑾峰彇瀛︾敓鍒楄〃澶辫触'
  } finally {
    loading.value = false
  }
}

const resetFilters = (): void => {
  filters.search = ''
  filters.major = ''
  filters.grade = ''
  filters.health_status = ''
  void loadStudents()
}

const openStudentModal = (student?: Student): void => {
  // 缂栬緫鏃跺洖濉綋鍓嶅鐢熻祫鏂欙紱鏂板鏃舵竻绌鸿崏绋匡紝閬垮厤娈嬬暀涓婁竴娆″脊绐楀唴瀹广€?
  if (student) {
    studentDraft.id = student.id
    studentDraft.student_id = student.student_id
    studentDraft.username = student.username
    studentDraft.password = ''
    studentDraft.email = student.email
    studentDraft.full_name = student.full_name
    studentDraft.major = student.major
    studentDraft.grade = student.grade
    studentDraft.class_name = student.class_name || ''
    studentDraft.phone = student.phone || ''
    studentDraft.gender = student.gender || ''
    studentDraft.dob = student.dob || ''
    studentDraft.health_status = student.health_status
  } else {
    studentDraft.id = 0
    studentDraft.student_id = ''
    studentDraft.username = ''
    studentDraft.password = ''
    studentDraft.email = ''
    studentDraft.full_name = ''
    studentDraft.major = ''
    studentDraft.grade = ''
    studentDraft.class_name = ''
    studentDraft.phone = ''
    studentDraft.gender = ''
    studentDraft.dob = ''
    studentDraft.health_status = '鑹ソ'
  }
  resetStudentTouched()
  studentModalOpen.value = true
}

const submitStudent = async (): Promise<void> => {
  resetMessages()
  touchAllStudentFields()
  const validationMessage = validateStudentFormDraft(studentDraft)
  if (validationMessage) {
    errorMessage.value = validationMessage
    return
  }
  actionLoading.value = true
  try {
    // 鍚屼竴涓脊绐楀悓鏃舵壙杞芥柊澧炲拰缂栬緫锛屼緷鎹?id 鍐冲畾璋冪敤 create 杩樻槸 update銆?
    if (studentDraft.id) {
      await studentService.update(studentDraft.id, {
        full_name: studentDraft.full_name,
        email: studentDraft.email,
        phone: studentDraft.phone,
        major: studentDraft.major,
        grade: studentDraft.grade,
        class_name: studentDraft.class_name || undefined,
        health_status: studentDraft.health_status,
        gender: studentDraft.gender || undefined,
        dob: studentDraft.dob || undefined
      })
      successMessage.value = '学生信息已更新'
    } else {
      await studentService.create({
        student_id: studentDraft.student_id,
        username: studentDraft.username,
        password: studentDraft.password,
        email: studentDraft.email,
        full_name: studentDraft.full_name,
        major: studentDraft.major,
        grade: studentDraft.grade,
        class_name: studentDraft.class_name || undefined,
        phone: studentDraft.phone,
        gender: studentDraft.gender || undefined,
        dob: studentDraft.dob || undefined
      })
      successMessage.value = '学生已创建'
    }
    studentModalOpen.value = false
    await loadStudents()
  } catch (error) {
    errorMessage.value = resolveValidationError(error, '保存学生失败')
  } finally {
    actionLoading.value = false
  }
}

const deleteStudent = async (studentId: number): Promise<void> => {
  if (!window.confirm('确定删除该学生吗？')) return
  resetMessages()
  try {
    await studentService.remove(studentId)
    successMessage.value = '学生已删除'
    await loadStudents()
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '删除学生失败'
  }
}

const openHealthProfile = async (student: Student): Promise<void> => {
  // 鍋ュ悍妗ｆ鍗曠嫭鎸夊鐢熷姞杞斤紝閬垮厤鍒楄〃鎺ュ彛鎼哄甫杩囧ぇ鐨勭粨鏋勫寲鐥呭彶鏁版嵁銆?
  resetMessages()
  healthStudentId.value = student.id
  try {
    const profile = await studentService.getHealthProfile(student.id)
    fillHealthDraft(profile)
    healthModalOpen.value = true
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '鑾峰彇鍋ュ悍妗ｆ澶辫触'
  }
}

const fillHealthDraft = (profile: HealthProfile): void => {
  // 灏嗗悗绔粨鏋勫寲鏁扮粍杞崲涓哄彲缂栬緫鏂囨湰锛屼究浜庣鐞嗗憳鎵归噺缁存姢杩囨晱鍙插拰鏃㈠線鍙层€?
  healthDraft.blood_type = profile.blood_type || ''
  healthDraft.last_checkup_date = profile.last_checkup_date ? profile.last_checkup_date.slice(0, 16) : ''
  healthDraft.allergies_text = (profile.allergies || []).join(', ')
  healthDraft.medical_history_text = (profile.medical_history || [])
    .map((item) => `${item.condition}|${item.date}|${item.notes || ''}`)
    .join('\n')
  healthDraft.emergency_contact.name = profile.emergency_contact?.name || ''
  healthDraft.emergency_contact.phone = profile.emergency_contact?.phone || ''
  healthDraft.emergency_contact.relationship = profile.emergency_contact?.relationship || ''
}

const submitHealthProfile = async (): Promise<void> => {
  if (!healthStudentId.value) return
  resetMessages()
  actionLoading.value = true
  try {
    // 姣忚鏃㈠線鍙叉寜 condition|date|notes 瑙ｆ瀽锛屼繚鎸佺晫闈㈣交閲忓悓鏃跺吋瀹圭粨鏋勫寲瀛樺偍銆?
    const medicalHistory = healthDraft.medical_history_text
      .split('\n')
      .map((line) => line.trim())
      .filter(Boolean)
      .map((line) => {
        const [condition, date, notes] = line.split('|')
        return {
          condition: condition?.trim(),
          date: date?.trim(),
          notes: notes?.trim() || undefined
        }
      })

    await studentService.updateHealthProfile(healthStudentId.value, {
      blood_type: healthDraft.blood_type || undefined,
      last_checkup_date: healthDraft.last_checkup_date || undefined,
      allergies: healthDraft.allergies_text.split(',').map((item) => item.trim()).filter(Boolean),
      medical_history: medicalHistory,
      emergency_contact: {
        name: healthDraft.emergency_contact.name,
        phone: healthDraft.emergency_contact.phone,
        relationship: healthDraft.emergency_contact.relationship
      }
    })
    successMessage.value = '健康档案已更新'
    healthModalOpen.value = false
    await loadStudents()
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '更新健康档案失败'
  } finally {
    actionLoading.value = false
  }
}

onMounted(() => {
  void loadStudents()
})
</script>

<style scoped>
.action-stack {
  display: grid;
  gap: 8px;
}
</style>


